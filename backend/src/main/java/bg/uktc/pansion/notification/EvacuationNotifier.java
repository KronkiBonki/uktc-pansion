package bg.uktc.pansion.notification;

import bg.uktc.pansion.notification.event.EvacuationStartedEvent;
import bg.uktc.pansion.service.support.DateTimeService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class EvacuationNotifier {

    private final NotificationService notifications;
    private final DateTimeService dateTime;

    public EvacuationNotifier(NotificationService notifications, DateTimeService dateTime) {
        this.notifications = notifications;
        this.dateTime = dateTime;
    }

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onEvacuationStarted(EvacuationStartedEvent event) {
        String kind = event.drill() ? "Учебна евакуация" : "ЕВАКУАЦИЯ";
        String body = kind + " на Общежитие " + event.dormitory().getValue() + ".\n\n"
                + "1. Напуснете сградата по указаните маршрути.\n"
                + "2. При задимяване се движете близо до пода.\n"
                + "3. Съберете се на сборния пункт.\n\n"
                + "Започната от: " + event.startedBy() + '\n'
                + "Час: " + dateTime.formatBgNow() + "\n\n"
                + "При пожар или опасност за живота звънете на 112.";
        notifications.sendMany(event.emails(), kind + " — Общежитие " + event.dormitory().getValue(), body, "evacuation");
    }
}
