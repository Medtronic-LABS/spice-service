package com.mdtlabs.coreplatform.spiceservice.common;

import java.util.List;
import java.util.stream.Collectors;

import com.mdtlabs.coreplatform.spiceservice.common.dto.PolicyProblem;

/**
 * UHIS-3820 (WB1-B2): a Workflow Builder change that is refused, answered with HTTP 422 by
 * {@link PolicyViolationHandler}.
 * <ul>
 *   <li>{@link #POLICY_VIOLATION}: the change is outside what this release allows (PRD 11.4); it is never saved.</li>
 *   <li>{@link #PUBLISH_BLOCKED}: the draft has content errors (PRD 11.1 to 11.3); it is kept, but cannot be
 *       published until they are fixed.</li>
 * </ul>
 */
public class PolicyViolationException extends RuntimeException {

    public static final String POLICY_VIOLATION = "policy_violation";
    public static final String PUBLISH_BLOCKED = "publish_blocked";

    private final String code;
    private final transient List<PolicyProblem> problems;

    private PolicyViolationException(String code, String prefix, List<PolicyProblem> problems) {
        super(prefix + problems.stream().map(PolicyProblem::message).collect(Collectors.joining("; ")));
        this.code = code;
        this.problems = List.copyOf(problems);
    }

    /** The change is not allowed in this release. */
    public static PolicyViolationException violation(List<PolicyProblem> problems) {
        return new PolicyViolationException(POLICY_VIOLATION, "Not allowed in this version of the Workflow Builder: ", problems);
    }

    /** The draft cannot be published until these are fixed. */
    public static PolicyViolationException publishBlocked(List<PolicyProblem> problems) {
        return new PolicyViolationException(PUBLISH_BLOCKED, "Fix these before publishing: ", problems);
    }

    public String getCode() {
        return code;
    }

    public List<PolicyProblem> getProblems() {
        return problems;
    }
}
