package bg.uktc.pansion.web.mapper;

import bg.uktc.pansion.domain.entity.Announcement;
import bg.uktc.pansion.domain.entity.CalendarEvent;
import bg.uktc.pansion.domain.entity.EmailNotification;
import bg.uktc.pansion.domain.entity.KitchenRequest;
import bg.uktc.pansion.domain.entity.RepairRequest;
import bg.uktc.pansion.domain.entity.SosAlert;
import bg.uktc.pansion.domain.entity.StudentStatus;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.repository.projection.DailySummaryRow;
import bg.uktc.pansion.repository.projection.OccupancyRow;
import bg.uktc.pansion.service.CalendarSnapshot;
import bg.uktc.pansion.service.KitchenSnapshot;
import bg.uktc.pansion.service.NotificationFeedItem;
import bg.uktc.pansion.service.RosterEntry;
import bg.uktc.pansion.web.dto.response.AnnouncementResponse;
import bg.uktc.pansion.web.dto.response.AttendanceResponse;
import bg.uktc.pansion.web.dto.response.CalendarDataResponse;
import bg.uktc.pansion.web.dto.response.CalendarEventResponse;
import bg.uktc.pansion.web.dto.response.DailySummaryResponse;
import bg.uktc.pansion.web.dto.response.HistoryEntryResponse;
import bg.uktc.pansion.web.dto.response.KitchenRequestResponse;
import bg.uktc.pansion.web.dto.response.KitchenSnapshotResponse;
import bg.uktc.pansion.web.dto.response.NotificationFeedItemResponse;
import bg.uktc.pansion.web.dto.response.NotificationResponse;
import bg.uktc.pansion.web.dto.response.OccupancySummaryResponse;
import bg.uktc.pansion.web.dto.response.PendingRequestResponse;
import bg.uktc.pansion.web.dto.response.RepairRequestResponse;
import bg.uktc.pansion.web.dto.response.RosterEntryResponse;
import bg.uktc.pansion.web.dto.response.SosAlertResponse;
import bg.uktc.pansion.web.dto.response.UserResponse;
import bg.uktc.pansion.web.dto.response.WeekRecordResponse;

import java.util.List;

/**
 * Pure entity-to-DTO translation. Stateless static methods keep the mapping responsibility isolated
 * from controllers and services (SRP).
 */
public final class ApiMapper {

    private ApiMapper() {
    }

    public static UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                value(user.getRole()),
                value(user.getDormitory()),
                user.isEmailVerified(),
                user.getCreatedAt(),
                user.getAvatar(),
                user.getRoom());
    }

    public static HistoryEntryResponse toHistoryEntry(StudentStatus status) {
        User reviewer = status.getApprovedBy();
        return new HistoryEntryResponse(
                value(status.getStatus()),
                status.getLocation(),
                status.getSignature(),
                status.getReviewSignature(),
                value(status.getApprovalStatus()),
                status.getApprovedAt(),
                status.getTimestamp(),
                reviewer == null ? null : reviewer.getFullName(),
                reviewer == null ? null : value(reviewer.getRole()));
    }

    public static WeekRecordResponse toWeekRecord(StudentStatus status) {
        User student = status.getStudent();
        return new WeekRecordResponse(
                student.getId(),
                status.getId(),
                student.getFullName(),
                student.getEmail(),
                value(student.getDormitory()),
                student.getRoom(),
                value(status.getStatus()),
                status.getTimestamp(),
                status.getLocation(),
                status.getSignature(),
                value(status.getApprovalStatus()));
    }

    public static PendingRequestResponse toPendingRequest(StudentStatus status) {
        User student = status.getStudent();
        return new PendingRequestResponse(
                status.getId(),
                student.getId(),
                student.getFullName(),
                student.getEmail(),
                value(student.getDormitory()),
                student.getRoom(),
                status.getLocation(),
                status.getSignature(),
                status.getReviewSignature(),
                status.getTimestamp());
    }

    public static CalendarEventResponse toEvent(CalendarEvent event) {
        return new CalendarEventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getEventDate(),
                event.getEndDate(),
                event.getCreatedAt(),
                event.getCreatedBy() == null ? null : event.getCreatedBy().getFullName());
    }

    public static DailySummaryResponse toSummary(DailySummaryRow row) {
        return new DailySummaryResponse(
                row.getDay(), row.getEnrolledCount(), row.getUnenrolledCount(), row.getPendingCount());
    }

    public static AttendanceResponse toAttendance(StudentStatus status) {
        return new AttendanceResponse(
                status.getId(),
                value(status.getStatus()),
                status.getLocation(),
                status.getSignature(),
                value(status.getApprovalStatus()),
                status.getApprovedAt(),
                status.getTimestamp());
    }

    public static NotificationResponse toNotification(EmailNotification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getRecipientEmail(),
                notification.getSubject(),
                notification.getEventType(),
                value(notification.getStatus()),
                notification.getErrorMessage(),
                notification.getCreatedAt());
    }

    public static CalendarDataResponse toCalendarData(CalendarSnapshot snapshot) {
        List<CalendarEventResponse> events = snapshot.events().stream().map(ApiMapper::toEvent).toList();
        List<DailySummaryResponse> summary = snapshot.dailySummary() == null ? null
                : snapshot.dailySummary().stream().map(ApiMapper::toSummary).toList();
        List<AttendanceResponse> attendance = snapshot.attendance() == null ? null
                : snapshot.attendance().stream().map(ApiMapper::toAttendance).toList();
        return new CalendarDataResponse(
                snapshot.month(), events, snapshot.canManageEvents(), summary, attendance);
    }

    public static RepairRequestResponse toRepairRequest(RepairRequest request) {
        User student = request.getStudent();
        User handledBy = request.getHandledBy();
        return new RepairRequestResponse(
                request.getId(),
                student.getId(),
                student.getFullName(),
                value(student.getDormitory()),
                student.getRoom(),
                request.getLocation(),
                value(request.getCategory()),
                request.getDescription(),
                request.isUrgent(),
                value(request.getStatus()),
                request.getStaffComment(),
                handledBy == null ? null : handledBy.getFullName(),
                request.getCreatedAt(),
                request.getUpdatedAt());
    }

    public static AnnouncementResponse toAnnouncement(Announcement announcement) {
        User author = announcement.getAuthor();
        return new AnnouncementResponse(
                announcement.getId(),
                announcement.getTitle(),
                announcement.getBody(),
                announcement.getDormitory() == null ? "all" : announcement.getDormitory().getValue(),
                announcement.isImportant(),
                announcement.getVisibleUntil(),
                announcement.isEmailed(),
                author == null ? null : author.getId(),
                author == null ? null : author.getFullName(),
                author == null ? null : value(author.getRole()),
                author == null ? null : author.getAvatar(),
                announcement.getCreatedAt(),
                announcement.getUpdatedAt());
    }

    public static KitchenSnapshotResponse toKitchenSnapshot(KitchenSnapshot snapshot) {
        var inUse = snapshot.inUse();
        List<KitchenSnapshotResponse.DeviceState> devices = snapshot.devices().stream()
                .map(state -> {
                    KitchenRequest request = state.usedBy();
                    KitchenSnapshotResponse.UsedBy usedBy = request == null ? null : new KitchenSnapshotResponse.UsedBy(
                            request.getId(),
                            request.getStudent().getFullName(),
                            request.getStudent().getRoom(),
                            value(request.getStudent().getDormitory()));
                    return new KitchenSnapshotResponse.DeviceState(
                            state.device().getValue(), state.device().group().name().toLowerCase(), usedBy, state.until());
                })
                .toList();
        return new KitchenSnapshotResponse(
                snapshot.staffView(),
                snapshot.canReview(),
                devices,
                snapshot.pending().stream().map(request -> toKitchenRequest(request, inUse)).toList(),
                snapshot.active().stream().map(request -> toKitchenRequest(request, inUse)).toList(),
                snapshot.mine().stream().map(request -> toKitchenRequest(request, inUse)).toList());
    }

    private static KitchenRequestResponse toKitchenRequest(
            KitchenRequest request,
            java.util.Map<Long, java.util.Map<bg.uktc.pansion.domain.enums.KitchenDevice, java.time.Instant>> inUse) {
        User student = request.getStudent();
        User reviewer = request.getReviewedBy();
        var active = inUse.getOrDefault(request.getId(), java.util.Map.of());
        List<KitchenRequestResponse.Device> devices = request.getDevices().stream()
                .map(item -> new KitchenRequestResponse.Device(
                        item.getDevice().getValue(),
                        item.getDevice().group().name().toLowerCase(),
                        item.getReleasedAt() != null,
                        active.containsKey(item.getDevice()),
                        request.getReviewedAt() == null ? null : request.getReviewedAt().plus(item.getDevice().maxUse())))
                .toList();
        return new KitchenRequestResponse(
                request.getId(),
                student.getId(),
                student.getFullName(),
                student.getRoom(),
                value(student.getDormitory()),
                devices,
                request.getNote(),
                value(request.getStatus()),
                !active.isEmpty(),
                reviewer == null ? null : reviewer.getFullName(),
                request.getReviewedAt(),
                request.getFinishedAt(),
                request.getCreatedAt());
    }

    public static SosAlertResponse toSosAlert(SosAlert alert) {
        User student = alert.getStudent();
        User acknowledgedBy = alert.getAcknowledgedBy();
        User resolvedBy = alert.getResolvedBy();
        return new SosAlertResponse(
                alert.getId(),
                student.getId(),
                student.getFullName(),
                student.getRoom(),
                value(student.getDormitory()),
                student.getAvatar(),
                value(alert.getCategory()),
                alert.getMessage(),
                value(alert.getStatus()),
                acknowledgedBy == null ? null : acknowledgedBy.getFullName(),
                alert.getAcknowledgedAt(),
                resolvedBy == null ? null : resolvedBy.getFullName(),
                alert.getResolvedAt(),
                alert.getResolutionNote(),
                alert.getCreatedAt());
    }

    public static RosterEntryResponse toRosterEntry(RosterEntry entry) {
        User student = entry.student();
        StudentStatus status = entry.status();
        return new RosterEntryResponse(
                student.getId(),
                student.getFullName(),
                student.getEmail(),
                value(student.getDormitory()),
                student.getRoom(),
                status == null ? null : value(status.getStatus()),
                status == null ? null : value(status.getApprovalStatus()),
                status == null ? null : status.getTimestamp());
    }

    public static NotificationFeedItemResponse toFeedItem(NotificationFeedItem item) {
        return new NotificationFeedItemResponse(
                item.id(), item.type(), item.severity(), item.title(), item.message(), item.createdAt());
    }

    public static OccupancySummaryResponse toOccupancySummary(List<OccupancyRow> rows) {
        List<OccupancySummaryResponse.DormitoryOccupancy> dormitories = rows.stream()
                .map(ApiMapper::toDormitoryOccupancy)
                .toList();
        long total = dormitories.stream().mapToLong(OccupancySummaryResponse.DormitoryOccupancy::total).sum();
        long enrolled = dormitories.stream().mapToLong(OccupancySummaryResponse.DormitoryOccupancy::enrolled).sum();
        long away = dormitories.stream().mapToLong(OccupancySummaryResponse.DormitoryOccupancy::away).sum();
        long pending = dormitories.stream().mapToLong(OccupancySummaryResponse.DormitoryOccupancy::pending).sum();
        long unknown = dormitories.stream().mapToLong(OccupancySummaryResponse.DormitoryOccupancy::unknown).sum();
        return new OccupancySummaryResponse(total, enrolled, away, pending, unknown, dormitories);
    }

    private static OccupancySummaryResponse.DormitoryOccupancy toDormitoryOccupancy(OccupancyRow row) {
        long unknown = row.getTotalCount() - row.getEnrolledCount() - row.getAwayCount() - row.getPendingCount();
        return new OccupancySummaryResponse.DormitoryOccupancy(
                row.getDormitory(),
                row.getTotalCount(),
                row.getEnrolledCount(),
                row.getAwayCount(),
                row.getPendingCount(),
                Math.max(0, unknown));
    }

    private static String value(Role role) {
        return role == null ? null : role.getValue();
    }

    private static String value(Dormitory dormitory) {
        return dormitory == null ? null : dormitory.getValue();
    }

    private static String value(bg.uktc.pansion.domain.enums.PersistableEnum persistable) {
        return persistable == null ? null : persistable.getValue();
    }
}
