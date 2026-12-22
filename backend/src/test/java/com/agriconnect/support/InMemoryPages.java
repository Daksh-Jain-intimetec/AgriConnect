package com.agriconnect.support;

import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import java.util.List;

final class InMemoryPages {

    private InMemoryPages() {
    }

    static <T> Page<T> page(List<T> all, PageRequest pageRequest) {
        int from = Math.min(all.size(), pageRequest.page() * pageRequest.size());
        int to = Math.min(all.size(), from + pageRequest.size());
        return new Page<>(all.subList(from, to), pageRequest.page(), pageRequest.size(), all.size());
    }
}
