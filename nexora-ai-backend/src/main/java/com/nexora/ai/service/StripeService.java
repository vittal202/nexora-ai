package com.nexora.ai.service;

import com.stripe.Stripe;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import com.nexora.ai.entity.Subscription;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;

@Service
public class StripeService {

    @Value("${stripe.api.key}")
    private String stripeApiKey;

    // Mapping from internal Plan enum to Stripe Price IDs
    private static final Map<Subscription.SubscriptionPlan, String> PLAN_PRICE_MAP = new HashMap<>();

    static {
        // Replace with actual Stripe Price IDs
        PLAN_PRICE_MAP.put(Subscription.SubscriptionPlan.PRO, "price_placeholder_pro");
        PLAN_PRICE_MAP.put(Subscription.SubscriptionPlan.ENTERPRISE, "price_placeholder_enterprise");
    }

    @PostConstruct
    public void init() {
        Stripe.apiKey = stripeApiKey;
    }

    public String createCheckoutSession(Long organizationId, Subscription.SubscriptionPlan plan) throws Exception {
        String priceId = PLAN_PRICE_MAP.get(plan);
        if (priceId == null) {
            throw new IllegalArgumentException("Invalid plan selected");
        }

        // Success and Cancel URLs - pointing to frontend or backend redirect endpoints
        // Success and Cancel URLs - pointing to frontend or backend redirect endpoints
        // Ideally point to frontend success page
        String successUrl = "http://localhost:8080/api/billing/success?session_id={CHECKOUT_SESSION_ID}";
        String cancelUrl = "http://localhost:8080/api/billing/cancel";

        SessionCreateParams params = SessionCreateParams.builder()
                .addPaymentMethodType(SessionCreateParams.PaymentMethodType.CARD)
                .setMode(SessionCreateParams.Mode.SUBSCRIPTION)
                .setSuccessUrl(successUrl)
                .setCancelUrl(cancelUrl)
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPrice(priceId)
                        .build())
                .putMetadata("organizationId", organizationId.toString())
                .putMetadata("plan", plan.name())
                .build();

        Session session = Session.create(params);
        return session.getUrl();
    }

    public Session retrieveSession(String sessionId) throws Exception {
        return Session.retrieve(sessionId);
    }
}
