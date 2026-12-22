package com.agriconnect.advisor.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RuleSetRepository {

    Optional<RuleSet> findById(long id);

    Optional<RuleSet> findActive(long cropId);

    /** Newest version first. */
    List<RuleSet> findByCrop(long cropId);

    int maxVersion(long cropId);

    RuleSet create(RuleSet ruleSet);

    /** Makes this version the only active one for its crop. */
    void activate(RuleSet ruleSet, Instant now);

    /** Leaves the crop with no active version, which turns the advisor off for that crop. */
    void deactivate(RuleSet ruleSet);
}
