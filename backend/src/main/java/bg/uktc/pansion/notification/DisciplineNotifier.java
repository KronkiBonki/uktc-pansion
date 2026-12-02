package bg.uktc.pansion.notification;

import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.notification.event.NoiseReportedEvent;
import bg.uktc.pansion.notification.event.PenaltyNoticeEvent;
import bg.uktc.pansion.service.support.DateTimeService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Emails for the discipline features, sent after the change is saved. */
@Component
public class DisciplineNotifier {

    private final NotificationService notifications;
    private final DateTimeService dateTime;

    public DisciplineNotifier(NotificationService notifications, DateTimeService dateTime) {
        this.notifications = notifications;
        this.dateTime = dateTime;
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPenaltyNotice(PenaltyNoticeEvent event) {
        String room = event.studentRoom() == null ? "" : ", стая " + event.studentRoom();
        String body = "Ученик достигна " + event.totalGiven() + " оборки общо.\n\n"
                + "Ученик: " + event.studentName() + room + '\n'
                + "Общежитие: " + dormitoryLabel(event.dormitory()) + '\n'
                + "Оборки общо: " + event.totalGiven() + '\n'
                + "Остават за изпълнение: " + event.remaining() + '\n'
                + "Час: " + dateTime.formatBgNow()
                + "\n\nМоже би е време за разговор с ученика или с родителите му. "
                + "Подробности има в UKTC Pansion → Дисциплина.";
        notifications.sendMany(event.adminEmails(),
                "Дисциплина: " + event.studentName() + " — " + event.totalGiven() + " оборки",
                body,
                "discipline_notice");
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onNoiseReported(NoiseReportedEvent event) {
        StringBuilder body = new StringBuilder()
                .append("Получен е сигнал за шум.\n\n")
                .append("Стая: ").append(event.room()).append('\n')
                .append("Подаден от: ").append(event.reporterName())
                .append(event.reporterRoom() == null ? "" : " (стая " + event.reporterRoom() + ")").append('\n')
                .append("Общежитие: ").append(dormitoryLabel(event.dormitory())).append('\n');
        if (event.note() != null) {
            body.append("Бележка: ").append(event.note()).append('\n');
        }
        body.append("Час: ").append(dateTime.formatBgNow())
                .append("\n\nСлед проверка натиснете „Проверено“ в UKTC Pansion → Дисциплина.");
        notifications.sendMany(event.staffEmails(), "Шум от стая " + event.room(), body.toString(), "noise_report");
    }

    private static String dormitoryLabel(Dormitory dormitory) {
        return dormitory == null ? "—" : "Общежитие " + dormitory.getValue();
    }
}
