package com.agriconnect.advisor.domain;

/** One part of the readiness score (section 11.3). New factors can be added without changing existing ones. */
public interface ScoringFactor {

    FactorScore score(ScoringContext context);
}
