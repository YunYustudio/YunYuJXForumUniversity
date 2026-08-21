package yunyu.jxforum.core.payment.handler;

import yunyu.jxforum.core.payment.entity.PaymentOrder;
import yunyu.jxforum.core.payment.entity.PaymentRefund;
import yunyu.jxforum.core.payment.entity.PaymentTransfer;

/**
 * 业务侧资金事件回调 SPI —— 支付中心与业务域之间唯一的耦合点。
 *
 * <p>接入新业务（会员、充值、商城…）时<b>只需实现本接口并声明为 Spring Bean</b>，
 * 支付中心会按 {@link #businessType()} 自动路由，无需改动支付中心任何代码。
 *
 * <p><b>实现约定（非常重要）：</b>
 * <ol>
 *   <li>方法在支付中心的<b>同一个事务</b>内被调用：业务状态与支付台账要么一起成功、要么一起回滚，
 *       不会出现"钱到账了但订单没推进"的裂开状态</li>
 *   <li>必须<b>幂等</b>：微信回调会重发，同一事件可能被投递多次；
 *       实现里请用条件更新（{@code where status = 期望旧值}）而非无条件覆盖</li>
 *   <li>不要吞异常：抛出异常会让支付中心回滚并对微信返回失败，微信将按退避策略重投，这是我们想要的</li>
 * </ol>
 *
 * @author 蕴宇数字智创工作室
 */
public interface PaymentBizHandler {

    /** 本处理器负责的业务类型，对应 {@code payment_order.business_type}。 */
    String businessType();

    /** 支付成功（回调或主动查单确认）。 */
    default void onPaySuccess(PaymentOrder order) {
    }

    /** 支付单关闭（超时未支付/已撤销），业务侧一般需要释放库存或取消订单。 */
    default void onPayClosed(PaymentOrder order) {
    }

    /** 退款成功。 */
    default void onRefundSuccess(PaymentRefund refund) {
    }

    /** 退款失败/关闭（需人工介入）。 */
    default void onRefundFailed(PaymentRefund refund) {
    }

    /** 转账已受理但需要收款人在小程序内确认收款。 */
    default void onTransferWaitUserConfirm(PaymentTransfer transfer) {
    }

    /** 转账成功（钱已到收款人零钱）。 */
    default void onTransferSuccess(PaymentTransfer transfer) {
    }

    /** 转账终态失败或被撤销（钱没出去，业务侧可安全重试或改走人工）。 */
    default void onTransferFailed(PaymentTransfer transfer) {
    }
}
