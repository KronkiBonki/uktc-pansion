package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.Announcement;
import bg.uktc.pansion.domain.entity.KitchenRequest;
import bg.uktc.pansion.domain.entity.RepairRequest;
import bg.uktc.pansion.domain.entity.SosAlert;
import bg.uktc.pansion.domain.entity.StudentStatus;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.ApprovalStatus;
import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.EnrollmentStatus;
import bg.uktc.pansion.domain.enums.KitchenDevice;
import bg.uktc.pansion.domain.enums.KitchenRequestStatus;
import bg.uktc.pansion.domain.enums.RepairStatus;
import bg.uktc.pansion.domain.enums.SosStatus;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.repository.AnnouncementRepository;
import bg.uktc.pansion.repository.KitchenRequestRepository;
import bg.uktc.pansion.repository.RepairRequestRepository;
import bg.uktc.pansion.repository.SosAlertRepository;
import bg.uktc.pansion.repository.StudentStatusRepository;
import bg.uktc.pansion.service.NotificationFeedItem;
import bg.uktc.pansion.service.NotificationFeedService;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.support.DateTimeService;
import bg.uktc.pansion.service.support.KitchenRules;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class NotificationFeedServiceImpl implements NotificationFeedService {

    private final StudentStatusRepository statusRepository;
    private final RepairRequestRepository repairRepository;
    private final AnnouncementRepository announcementRepository;
    private final KitchenRequestRepository kitchenRepository;
    private final KitchenRules kitchenRules;
    private final SosAlertRepository sosRepository;
    private final Clock clock;
    private final UserService userService;
    private final DateTimeService dateTime;

    public NotificationFeedServiceImpl(StudentStatusRepository statusRepository,
                                       RepairRequestRepository repairRepository,
                                       AnnouncementRepository announcementRepository,
                                       KitchenRequestRepository kitchenRepository,
                                       KitchenRules kitchenRules,
                                       SosAlertRepository sosRepository,
                                       Clock clock,
                                       UserService userService,
                                       DateTimeService dateTime) {
        this.statusRepository = statusRepository;
        this.repairRepository = repairRepository;
        this.announcementRepository = announcementRepository;
        this.kitchenRepository = kitchenRepository;
        this.kitchenRules = kitchenRules;
        this.sosRepository = sosRepository;
        this.clock = clock;
        this.userService = userService;
        this.dateTime = dateTime;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationFeedItem> getFeed(Long userId) {
        User user = userService.getCurrentUser(userId);
        Instant now = dateTime.now();
        List<NotificationFeedItem> items = new ArrayList<>(sosItems(user, now));
        if (user.isStaff()) {
            items.addAll(staffFeed(user, now));
        } else if (user.getRole() == Role.MAINTENANCE) {
            items.addAll(newRepairs(null));
        } else {
            items.addAll(studentFeed(user));
        }
        items.addAll(recentAnnouncements(user, now));
        items.addAll(kitchenItems(user, now));
        return items;
    }

    /** Approvers (admins, dorm 1 counselors): kitchen requests waiting for approval. Students: decisions on their requests (last 2 h). */
    private List<NotificationFeedItem> kitchenItems(User user, Instant now) {
        List<NotificationFeedItem> items = new ArrayList<>();
        if (kitchenRules.canReview(user.getRole(), user.getDormitory())) {
            for (KitchenRequest request : kitchenRepository.findByStatusSince(
                    List.of(KitchenRequestStatus.PENDING), now.minus(Duration.ofHours(24)))) {
                items.add(new NotificationFeedItem(
                        "kitchen-" + request.getId(),
                        "kitchen_request",
                        "info",
                        request.getDevices().stream().allMatch(item -> item.getDevice().group() == KitchenDevice.Group.LAUNDRY)
                                ? "Заявка за пране" : "Заявка за кухнята",
                        request.getStudent().getFullName()
                                + (request.getStudent().getRoom() == null ? "" : " — стая " + request.getStudent().getRoom()),
                        request.getCreatedAt()));
            }
        } else if (user.getRole() == Role.STUDENT) {
            for (KitchenRequest request : kitchenRepository.findByStudentSince(user.getId(), now.minus(Duration.ofHours(2)))) {
                if (request.getStatus() != KitchenRequestStatus.APPROVED && request.getStatus() != KitchenRequestStatus.REJECTED) {
                    continue;
                }
                boolean approved = request.getStatus() == KitchenRequestStatus.APPROVED;
                items.add(new NotificationFeedItem(
                        "kitchen-" + request.getId() + "-" + request.getStatus().getValue(),
                        "kitchen_request",
                        approved ? "success" : "warning",
                        approved ? "Кухнята е одобрена" : "Заявката за кухнята е отказана",
                        approved ? "Можете да отидете. Натиснете „Приключих“, когато свършите." : "Опитайте по-късно.",
                        request.getReviewedAt() == null ? request.getCreatedAt() : request.getReviewedAt()));
            }
        }
        return items;
    }

    /** Staff: SOS alerts still open in their duty dorm (admins: all), always first. */
    private List<NotificationFeedItem> sosItems(User user, Instant now) {
        if (!user.isStaff()) {
            return List.of();
        }
        Dormitory scope = user.getRole() == Role.COUNSELOR ? user.getDormitory() : null;
        List<NotificationFeedItem> items = new ArrayList<>();
        for (SosAlert alert : sosRepository.findForStaff(
                List.of(SosStatus.OPEN, SosStatus.ACKNOWLEDGED), now.minus(Duration.ofHours(24)), scope)) {
            String room = alert.getStudent().getRoom() == null ? "" : ", стая " + alert.getStudent().getRoom();
            items.add(new NotificationFeedItem(
                    "sos-" + alert.getId() + "-" + alert.getStatus().getValue(),
                    "sos",
                    "warning",
                    alert.getStatus() == SosStatus.OPEN ? "SOS: " + alert.getStudent().getFullName() : "SOS (поето)",
                    alert.getStudent().getFullName() + room,
                    alert.getCreatedAt()));
        }
        return items;
    }

    /** Announcements from the last 3 days that this user can see, shown in the bell. */
    private List<NotificationFeedItem> recentAnnouncements(User user, Instant now) {
        Instant since = now.minus(Duration.ofDays(3));
        List<NotificationFeedItem> items = new ArrayList<>();
        for (Announcement announcement : announcementRepository.findVisible(user.getDormitory(), LocalDate.now(clock))) {
            if (announcement.getCreatedAt() == null || announcement.getCreatedAt().isBefore(since)) {
                continue;
            }
            items.add(new NotificationFeedItem(
                    "announcement-" + announcement.getId(),
                    "announcement",
                    announcement.isImportant() ? "warning" : "info",
                    announcement.isImportant() ? "Важно: " + announcement.getTitle() : announcement.getTitle(),
                    announcement.getBody().length() > 120
                            ? announcement.getBody().substring(0, 117) + "..."
                            : announcement.getBody(),
                    announcement.getCreatedAt()));
        }
        return items;
    }

    private List<NotificationFeedItem> staffFeed(User staff, Instant now) {
        Dormitory dormitory = staff.getRole() == Role.COUNSELOR ? staff.getDormitory() : null;
        List<NotificationFeedItem> items = new ArrayList<>();
        for (StudentStatus request : statusRepository.findPendingRequests(dormitory)) {
            long hours = Duration.between(request.getTimestamp(), now).toHours();
            String severity = hours >= 24 ? "warning" : "info";
            items.add(new NotificationFeedItem(
                    "pending-" + request.getId(),
                    "pending_request",
                    severity,
                    "Чакаща заявка за отписване",
                    request.getStudent().getFullName() + " — " + request.getLocation()
                            + " (подадена " + waitedLabel(hours) + ")",
                    request.getTimestamp()));
        }
        items.addAll(newRepairs(dormitory));
        return items;
    }

    /** New (not yet taken) repair requests; {@code dormitory = null} means every dorm. */
    private List<NotificationFeedItem> newRepairs(Dormitory dormitory) {
        List<NotificationFeedItem> items = new ArrayList<>();
        for (RepairRequest repair : repairRepository.findForStaff(dormitory)) {
            if (repair.getStatus() != RepairStatus.NEW) {
                continue;
            }
            items.add(new NotificationFeedItem(
                    "repair-" + repair.getId(),
                    "repair_request",
                    repair.isUrgent() ? "warning" : "info",
                    repair.isUrgent() ? "Спешен ремонт" : "Нова заявка за ремонт",
                    repair.getStudent().getFullName() + " — " + repair.getLocation(),
                    repair.getCreatedAt()));
        }
        return items;
    }

    private List<NotificationFeedItem> studentFeed(User student) {
        StudentStatus latest = statusRepository.findHistory(student.getId(), Limit.of(1)).stream()
                .findFirst().orElse(null);
        if (latest == null) {
            return List.of();
        }

        String id = "status-" + latest.getId();
        Instant when = latest.getTimestamp();
        if (latest.getApprovalStatus() == ApprovalStatus.PENDING) {
            return List.of(new NotificationFeedItem(id, "request_status", "info",
                    "Заявката ви чака одобрение",
                    "Изчаква решение от възпитател или администратор.", when));
        }
        if (latest.getStatus() == EnrollmentStatus.ENROLLED) {
            return List.of(new NotificationFeedItem(id, "request_status", "success",
                    "Записани сте в общежитието", "Текущ статус: записан.", when));
        }
        if (latest.getApprovalStatus() == ApprovalStatus.REJECTED) {
            return List.of(new NotificationFeedItem(id, "request_status", "warning",
                    "Отписването ви е отказано",
                    "Заявката ви за отписване беше отказана.", when));
        }
        return List.of(new NotificationFeedItem(id, "request_status", "success",
                "Отписването ви е одобрено", "Заявката ви за отписване беше одобрена.", when));
    }

    private String waitedLabel(long hours) {
        if (hours < 1) {
            return "преди по-малко от час";
        }
        if (hours < 24) {
            return "преди " + hours + " ч.";
        }
        long days = hours / 24;
        return "преди " + days + (days == 1 ? " ден" : " дни");
    }
}
