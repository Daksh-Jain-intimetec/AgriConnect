package com.agriconnect.payment.web;

import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.payment.application.PaymentService;
import com.agriconnect.payment.domain.PaymentStatus;
import com.agriconnect.payment.web.PaymentDtos.CentrePaymentsView;
import com.agriconnect.payment.web.PaymentDtos.HistoryView;
import com.agriconnect.payment.web.PaymentDtos.PaymentDetailView;
import com.agriconnect.payment.web.PaymentDtos.PaymentView;
import com.agriconnect.payment.web.PaymentDtos.StatusChangeRequest;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.web.PageResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Simulated payment endpoints. No real money moves anywhere (requirements 13.3). */
@RestController
public class PaymentController {

    private final PaymentService payments;
    private final CurrentUserProvider currentUser;

    public PaymentController(PaymentService payments, CurrentUserProvider currentUser) {
        this.payments = payments;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/payments/my")
    public PageResponse<PaymentView> mine(@RequestParam(required = false) PaymentStatus status,
                                          @RequestParam(required = false) Integer page,
                                          @RequestParam(required = false) Integer size) {
        return PageResponse.from(payments.mine(currentUser.current(), status, PageRequest.of(page, size))
                .map(PaymentView::from));
    }

    @GetMapping("/api/payments/{paymentId}")
    public PaymentDetailView details(@PathVariable long paymentId) {
        return detail(paymentId);
    }

    @PostMapping("/api/payments/{paymentId}/status")
    public PaymentDetailView changeStatus(@PathVariable long paymentId, @RequestBody StatusChangeRequest request) {
        payments.changeStatus(currentUser.current(), paymentId, request.status(), request.idempotencyKey(),
                request.note());
        return detail(paymentId);
    }

    @GetMapping("/api/centres/{centreId}/payments")
    public CentrePaymentsView forCentre(@PathVariable long centreId,
                                        @RequestParam(required = false) PaymentStatus status,
                                        @RequestParam(required = false) Integer page,
                                        @RequestParam(required = false) Integer size) {
        var result = payments.forCentre(currentUser.current(), centreId, status, PageRequest.of(page, size));
        var p = result.page();
        return new CentrePaymentsView(p.items().stream().map(PaymentView::from).toList(), p.page(), p.size(),
                p.totalItems(), p.totalPages(), PaymentDtos.totals(result.totals()), result.canUpdate());
    }

    private PaymentDetailView detail(long paymentId) {
        var d = payments.details(currentUser.current(), paymentId);
        return new PaymentDetailView(PaymentView.from(d.payment()),
                d.history().stream().map(HistoryView::from).toList(), d.canUpdate());
    }
}
