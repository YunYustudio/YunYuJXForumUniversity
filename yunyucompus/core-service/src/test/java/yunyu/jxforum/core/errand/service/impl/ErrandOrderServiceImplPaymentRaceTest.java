package yunyu.jxforum.core.errand.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;

import yunyu.jxforum.core.errand.entity.ErrandOrder;
import yunyu.jxforum.core.content.service.ContentAuditService;
import yunyu.jxforum.core.errand.mapper.ErrandOrderMapper;
import yunyu.jxforum.core.errand.review.service.ErrandReviewService;
import yunyu.jxforum.core.payment.constant.PaymentConstants;
import yunyu.jxforum.core.payment.entity.PaymentOrder;
import yunyu.jxforum.core.payment.entity.PaymentRefund;
import yunyu.jxforum.core.payment.service.PaymentService;
import yunyu.jxforum.core.runner.service.RunnerService;
import yunyu.jxforum.core.social.service.SocialService;
import yunyu.jxforum.core.support.config.SysConfigReader;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.support.event.DomainEventPublisher;
import yunyu.jxforum.core.support.lock.RedisDistributedLock;
import yunyu.jxforum.core.user.service.UserService;

class ErrandOrderServiceImplPaymentRaceTest {

    private ErrandOrderMapper orderMapper;
    private PaymentService paymentService;
    private ErrandOrderServiceImpl service;

    @BeforeAll
    static void initializeMybatisMetadata() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), "test"), ErrandOrder.class);
    }

    @BeforeEach
    void setUp() {
        orderMapper = mock(ErrandOrderMapper.class);
        paymentService = mock(PaymentService.class);
        service = new ErrandOrderServiceImpl(
                orderMapper,
                mock(UserService.class),
                mock(SocialService.class),
                mock(RunnerService.class),
                mock(ErrandReviewService.class),
                mock(StringRedisTemplate.class),
                mock(DomainEventPublisher.class),
                paymentService,
                mock(RedisDistributedLock.class),
                mock(SysConfigReader.class),
                mock(ContentAuditService.class));
    }

    @Test
    void cancelledOrderPayCallbackRecordsRefundIntentWithoutCallingWechatInTransaction() {
        ErrandOrder errand = new ErrandOrder();
        errand.setId(42L);
        errand.setStatus(CoreConstants.ERRAND_STATUS_CANCELLED);
        errand.setRefundStatus(CoreConstants.REFUND_STATUS_NONE);
        when(orderMapper.selectById(42L)).thenReturn(errand);

        PaymentOrder payment = paidPayment(42L, 1888);
        service.confirmPay(payment);

        verify(orderMapper).update(any(), any());
        verify(paymentService, never()).refund(any());
    }

    @Test
    void reconciliationStartsFullRefundForCancelledPaidOrder() {
        ErrandOrder errand = new ErrandOrder();
        errand.setId(42L);
        errand.setStatus(CoreConstants.ERRAND_STATUS_CANCELLED);
        errand.setRefundStatus(CoreConstants.REFUND_STATUS_PENDING);
        when(orderMapper.selectList(any())).thenReturn(List.of(errand));

        PaymentOrder payment = paidPayment(42L, 1888);
        when(paymentService.getPaymentByBusiness(PaymentConstants.BIZ_ERRAND, 42L)).thenReturn(payment);
        when(paymentService.getLatestRefund(PaymentConstants.BIZ_ERRAND, 42L, "WX-42")).thenReturn(null);
        PaymentRefund refund = new PaymentRefund();
        refund.setOutRefundNo("RF-42");
        refund.setStatus(PaymentConstants.REFUND_STATUS_PROCESSING);
        when(paymentService.refund(any())).thenReturn(refund);

        assertEquals(1, service.reconcileCancelledPaidOrders());

        ArgumentCaptor<PaymentService.RefundCommand> command =
                ArgumentCaptor.forClass(PaymentService.RefundCommand.class);
        verify(paymentService).refund(command.capture());
        assertEquals(42L, command.getValue().businessId());
        assertEquals("WX-42", command.getValue().outTradeNo());
        assertEquals(1888, command.getValue().refundFen());
    }

    private static PaymentOrder paidPayment(Long businessId, int amountFen) {
        PaymentOrder payment = new PaymentOrder();
        payment.setBusinessType(PaymentConstants.BIZ_ERRAND);
        payment.setBusinessId(businessId);
        payment.setOutTradeNo("WX-42");
        payment.setTransactionId("TX-42");
        payment.setStatus(PaymentConstants.PAY_STATUS_PAID);
        payment.setAmountFen(amountFen);
        payment.setRefundedFen(0);
        payment.setPaidAt(123456L);
        return payment;
    }
}
