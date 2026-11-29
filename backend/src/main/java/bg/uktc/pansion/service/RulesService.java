package bg.uktc.pansion.service;

public interface RulesService {

    RulesView current(Long userId);

    /** Admin only. Publishes a new version; every student has to confirm it again. */
    RulesView update(Long adminId, String body);

    /** Student confirms they have read the current rules. */
    RulesView acknowledge(Long studentId);
}
