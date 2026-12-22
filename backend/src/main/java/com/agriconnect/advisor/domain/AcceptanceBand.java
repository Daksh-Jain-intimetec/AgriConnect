package com.agriconnect.advisor.domain;

/** The plain-language estimate shown to the farmer (FR-13.5). Always labelled as an estimate. */
public enum AcceptanceBand {
    LIKELY, UNCERTAIN, UNLIKELY;

    /** A low-confidence result is never shown as Likely. */
    public static AcceptanceBand of(int score, RuleSet rules, boolean lowConfidence) {
        if (score >= rules.likelyThreshold()) {
            return lowConfidence ? UNCERTAIN : LIKELY;
        }
        return score < rules.unlikelyThreshold() ? UNLIKELY : UNCERTAIN;
    }
}
