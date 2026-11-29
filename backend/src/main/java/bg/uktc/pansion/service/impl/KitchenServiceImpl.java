package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.KitchenRequest;
import bg.uktc.pansion.domain.entity.KitchenRequestDevice;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.KitchenDevice;
import bg.uktc.pansion.domain.enums.KitchenRequestStatus;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.exception.NotFoundException;
import bg.uktc.pansion.repository.KitchenRequestRepository;
import bg.uktc.pansion.service.KitchenService;
import bg.uktc.pansion.service.KitchenSnapshot;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.support.DateTimeService;
import bg.uktc.pansion.service.support.KitchenRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class KitchenServiceImpl implements KitchenService {

    /** Older requests are ignored: approved devices free themselves within hours, stale pending ones expire. */
    static final Duration WINDOW = Duration.ofHours(24);
    static final int MAX_NOTE_LENGTH = 200;

    private final KitchenRequestRepository repository;
    private final UserService userService;
    private final KitchenRules rules;
    private final DateTimeService dateTime;

    public KitchenServiceImpl(KitchenRequestRepository repository,
                              UserService userService,
                              KitchenRules rules,
                              DateTimeService dateTime) {
        this.repository = repository;
        this.userService = userService;
        this.rules = rules;
        this.dateTime = dateTime;
    }

    @Override
    @Transactional(readOnly = true)
    public KitchenSnapshot snapshot(Long userId) {
        User user = userService.getCurrentUser(userId);
        Instant now = dateTime.now();
        Instant since = now.minus(WINDOW);

        List<KitchenRequest> approved = repository.findByStatusSince(List.of(KitchenRequestStatus.APPROVED), since);
        Map<Long, Map<KitchenDevice, Instant>> inUse = inUseByRequest(approved, now);
        List<KitchenRequest> active = approved.stream().filter(request -> inUse.containsKey(request.getId())).toList();

        Map<KitchenDevice, KitchenRequest> usedBy = new EnumMap<>(KitchenDevice.class);
        for (KitchenRequest request : active) {
            inUse.get(request.getId()).keySet().forEach(device -> usedBy.put(device, request));
        }
        List<KitchenSnapshot.DeviceState> devices = new ArrayList<>();
        for (KitchenDevice device : KitchenDevice.values()) {
            KitchenRequest request = usedBy.get(device);
            devices.add(new KitchenSnapshot.DeviceState(
                    device, request, request == null ? null : inUse.get(request.getId()).get(device)));
        }

        if (isStaff(user)) {
            List<KitchenRequest> pending = repository.findByStatusSince(List.of(KitchenRequestStatus.PENDING), since);
            return new KitchenSnapshot(true, rules.canReview(user.getRole(), user.getDormitory()),
                    devices, pending, active, List.of(), inUse);
        }
        List<KitchenRequest> mine = repository.findByStudentSince(user.getId(), since);
        Map<Long, Map<KitchenDevice, Instant>> mineInUse = new HashMap<>(inUseByRequest(mine, now));
        return new KitchenSnapshot(false, false, devices, List.of(), List.of(), mine, mineInUse);
    }

    @Override
    @Transactional
    public KitchenRequest create(Long studentId, Set<KitchenDevice> devices, String note) {
        User student = userService.getCurrentUser(studentId);
        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Само ученици подават заявки за кухнята.");
        }
        rules.validateDevices(devices);
        String cleanNote = note == null ? "" : note.trim();
        if (cleanNote.length() > MAX_NOTE_LENGTH) {
            throw new BadRequestException("Бележката е твърде дълга (до " + MAX_NOTE_LENGTH + " символа).");
        }
        Set<KitchenDevice> busy = busyDevices(dateTime.now(), null);
        busy.retainAll(devices);
        if (!busy.isEmpty()) {
            throw new BadRequestException("Заети в момента: " + names(busy) + ". Изберете други.");
        }
        return repository.save(new KitchenRequest(student, devices, cleanNote.isEmpty() ? null : cleanNote));
    }

    @Override
    @Transactional
    public KitchenRequest review(Long staffId, Long requestId, boolean approve) {
        User staff = userService.getCurrentUser(staffId);
        if (!rules.canReview(staff.getRole(), staff.getDormitory())) {
            throw new ForbiddenException("Заявките за кухнята се одобряват от възпитател в Общежитие 1.");
        }
        KitchenRequest request = find(requestId);
        if (request.getStatus() != KitchenRequestStatus.PENDING) {
            throw new BadRequestException("Заявката вече е обработена.");
        }
        Instant now = dateTime.now();
        if (approve) {
            Set<KitchenDevice> busy = busyDevices(now, request.getId());
            busy.retainAll(request.getDevices().stream().map(KitchenRequestDevice::getDevice).collect(Collectors.toSet()));
            if (!busy.isEmpty()) {
                throw new BadRequestException("Заети в момента: " + names(busy) + ". Откажете или изчакайте.");
            }
        }
        request.review(approve, staff, now);
        return repository.save(request);
    }

    @Override
    @Transactional
    public KitchenRequest finish(Long userId, Long requestId) {
        KitchenRequest request = requireOwnOrStaff(userId, requestId);
        if (request.getStatus() != KitchenRequestStatus.APPROVED) {
            throw new BadRequestException("Само одобрена заявка може да бъде приключена.");
        }
        request.finish(dateTime.now());
        return repository.save(request);
    }

    @Override
    @Transactional
    public KitchenRequest releaseDevice(Long userId, Long requestId, KitchenDevice device) {
        KitchenRequest request = requireOwnOrStaff(userId, requestId);
        if (request.getStatus() != KitchenRequestStatus.APPROVED) {
            throw new BadRequestException("Само одобрена заявка може да бъде освободена.");
        }
        if (device == null || !request.hasDevice(device)) {
            throw new BadRequestException("Този уред не е в заявката.");
        }
        request.releaseDevice(device, dateTime.now());
        return repository.save(request);
    }

    @Override
    @Transactional
    public KitchenRequest cancel(Long studentId, Long requestId) {
        User student = userService.getCurrentUser(studentId);
        KitchenRequest request = find(requestId);
        if (!request.getStudent().getId().equals(student.getId())) {
            throw new ForbiddenException("Нямате достъп до тази заявка.");
        }
        if (request.getStatus() != KitchenRequestStatus.PENDING) {
            throw new BadRequestException("Само чакаща заявка може да бъде отменена.");
        }
        request.cancel(dateTime.now());
        return repository.save(request);
    }

    /** For each request that still has a device in use: those devices and when each frees itself. */
    private Map<Long, Map<KitchenDevice, Instant>> inUseByRequest(List<KitchenRequest> requests, Instant now) {
        Map<Long, Map<KitchenDevice, Instant>> result = new HashMap<>();
        for (KitchenRequest request : requests) {
            Map<KitchenDevice, Instant> devices = new EnumMap<>(KitchenDevice.class);
            for (KitchenRequestDevice item : request.getDevices()) {
                if (rules.deviceInUse(request.getStatus(), item.getDevice(), request.getReviewedAt(), item.getReleasedAt(), now)) {
                    devices.put(item.getDevice(), rules.autoReleaseAt(item.getDevice(), request.getReviewedAt()));
                }
            }
            if (!devices.isEmpty()) {
                result.put(request.getId(), devices);
            }
        }
        return result;
    }

    private Set<KitchenDevice> busyDevices(Instant now, Long ignoreRequestId) {
        List<KitchenRequest> approved = repository.findByStatusSince(List.of(KitchenRequestStatus.APPROVED), now.minus(WINDOW))
                .stream()
                .filter(request -> !request.getId().equals(ignoreRequestId))
                .toList();
        Set<KitchenDevice> busy = java.util.EnumSet.noneOf(KitchenDevice.class);
        inUseByRequest(approved, now).values().forEach(devices -> busy.addAll(devices.keySet()));
        return busy;
    }

    private KitchenRequest requireOwnOrStaff(Long userId, Long requestId) {
        User user = userService.getCurrentUser(userId);
        KitchenRequest request = find(requestId);
        boolean own = request.getStudent().getId().equals(user.getId());
        if (!own && !isStaff(user)) {
            throw new ForbiddenException("Нямате достъп до тази заявка.");
        }
        return request;
    }

    private KitchenRequest find(Long requestId) {
        return repository.findByIdWithPeople(requestId)
                .orElseThrow(() -> new NotFoundException("Заявката не е намерена."));
    }

    private static String names(Set<KitchenDevice> devices) {
        return devices.stream().map(KitchenServiceImpl::label).collect(Collectors.joining(", "));
    }

    static String label(KitchenDevice device) {
        return switch (device) {
            case STOVE_1 -> "Котлон 1";
            case STOVE_2 -> "Котлон 2";
            case STOVE_3 -> "Котлон 3";
            case STOVE_4 -> "Котлон 4";
            case OVEN -> "Фурна";
            case MICROWAVE -> "Микровълнова";
            case WASHER_1 -> "Пералня 1";
            case WASHER_2 -> "Пералня 2";
            case WASHER_3 -> "Пералня 3";
            case DRYER -> "Сушилня";
        };
    }

    /** Admins and counselors (of either dorm) can view the kitchen and free devices. */
    private static boolean isStaff(User user) {
        return user.getRole() == Role.ADMIN || user.getRole() == Role.COUNSELOR;
    }
}
