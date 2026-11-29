package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.RoomInspection;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.InspectionPart;
import bg.uktc.pansion.domain.enums.InspectionRating;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.exception.NotFoundException;
import bg.uktc.pansion.repository.RoomInspectionRepository;
import bg.uktc.pansion.repository.UserRepository;
import bg.uktc.pansion.service.ApartmentView;
import bg.uktc.pansion.service.InspectionService;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.support.InspectionRules;
import bg.uktc.pansion.service.support.RoomUnits;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InspectionServiceImpl implements InspectionService {

    static final int MAX_NOTE_LENGTH = 200;

    private final RoomInspectionRepository repository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final InspectionRules rules;
    private final Clock clock;

    public InspectionServiceImpl(RoomInspectionRepository repository,
                                 UserRepository userRepository,
                                 UserService userService,
                                 InspectionRules rules,
                                 Clock clock) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.rules = rules;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApartmentView> board(Long staffId) {
        User staff = requireStaff(staffId);
        Dormitory scope = rules.scope(staff.getRole(), staff.getDormitory());
        LocalDate today = LocalDate.now(clock);

        Map<Key, List<RoomInspection>> history = repository.findSince(weekStart(today), scope).stream()
                .collect(Collectors.groupingBy(i -> new Key(i.getDormitory(), i.getUnit())));

        List<ApartmentView> result = new ArrayList<>();
        residentsByApartment(scope).forEach((key, residents) ->
                result.add(view(key, residents, history.getOrDefault(key, List.of()), today)));
        return result;
    }

    @Override
    @Transactional
    public ApartmentView save(Long staffId, Dormitory dormitory, String unit,
                              Map<InspectionPart, InspectionRating> ratings,
                              Map<InspectionPart, String> notes,
                              boolean recheck) {
        User staff = requireStaff(staffId);
        if (dormitory == null) {
            throw new BadRequestException("Изберете общежитие.");
        }
        if (!rules.canInspect(staff.getRole(), staff.getDormitory(), dormitory)) {
            throw new ForbiddenException("Днес дежурите в другото общежитие.");
        }
        String cleanUnit = RoomUnits.unitOf(unit);
        Key key = new Key(dormitory, cleanUnit);
        List<User> residents = residentsByApartment(dormitory).get(key);
        if (cleanUnit == null || residents == null) {
            throw new NotFoundException("В това общежитие няма ученици в апартамент " + unit + ".");
        }
        for (InspectionPart part : InspectionPart.values()) {
            if (ratings.get(part) == null) {
                throw new BadRequestException("Оценете всички части на апартамента.");
            }
        }
        Map<InspectionPart, String> cleanNotes = new EnumMap<>(InspectionPart.class);
        notes.forEach((part, note) -> {
            String text = clean(note);
            if (text != null && text.length() > MAX_NOTE_LENGTH) {
                throw new BadRequestException("Бележката е твърде дълга (до " + MAX_NOTE_LENGTH + " символа).");
            }
            cleanNotes.put(part, text);
        });

        LocalDate today = LocalDate.now(clock);
        RoomInspection inspection = repository.findOne(dormitory, cleanUnit, today)
                .orElseGet(() -> new RoomInspection(dormitory, cleanUnit, today));
        inspection.record(ratings, cleanNotes, rules.passed(ratings.values()), recheck, staff, clock.instant());
        repository.save(inspection);

        return view(key, residents, repository.findForUnitSince(dormitory, cleanUnit, weekStart(today)), today);
    }

    @Override
    @Transactional(readOnly = true)
    public ApartmentView mine(Long studentId) {
        User student = userService.getCurrentUser(studentId);
        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Само за ученици.");
        }
        String unit = RoomUnits.unitOf(student.getRoom());
        if (unit == null || student.getDormitory() == null) {
            return null;
        }
        Key key = new Key(student.getDormitory(), unit);
        LocalDate today = LocalDate.now(clock);
        List<User> residents = residentsByApartment(student.getDormitory()).getOrDefault(key, List.of(student));
        return view(key, residents, repository.findForUnitSince(student.getDormitory(), unit, weekStart(today)), today);
    }

    private ApartmentView view(Key key, List<User> residents, List<RoomInspection> week, LocalDate today) {
        RoomInspection todays = week.stream()
                .filter(i -> i.getInspectionDate().equals(today))
                .findFirst()
                .orElse(null);
        long failed = week.stream().filter(i -> !i.isPassed()).count();
        return new ApartmentView(key.dormitory(), key.unit(), residents, todays, week, failed,
                rules.isRepeatOffender(failed), today);
    }

    /** Students grouped by apartment (dorm + "217"), apartments in natural order (dorm 1 first, 101 before 1001). */
    private Map<Key, List<User>> residentsByApartment(Dormitory scope) {
        Map<Key, List<User>> grouped = userRepository.findStudentsByDormitory(scope).stream()
                .filter(student -> student.getDormitory() != null && RoomUnits.unitOf(student.getRoom()) != null)
                .sorted(Comparator.comparing(User::getRoom, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.groupingBy(
                        student -> new Key(student.getDormitory(), RoomUnits.unitOf(student.getRoom())),
                        LinkedHashMap::new,
                        Collectors.toList()));
        Map<Key, List<User>> sorted = new LinkedHashMap<>();
        grouped.keySet().stream()
                .sorted(Comparator.comparing((Key k) -> k.dormitory().getValue())
                        .thenComparingInt(k -> k.unit().length())
                        .thenComparing(Key::unit))
                .forEach(k -> sorted.put(k, grouped.get(k)));
        return sorted;
    }

    private static LocalDate weekStart(LocalDate today) {
        return today.minusDays(InspectionRules.REPEAT_WINDOW_DAYS - 1L);
    }

    private User requireStaff(Long userId) {
        User user = userService.getCurrentUser(userId);
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.COUNSELOR) {
            throw new ForbiddenException("Само администратор или възпитател проверява стаите.");
        }
        return user;
    }

    private static String clean(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record Key(Dormitory dormitory, String unit) {
    }
}
