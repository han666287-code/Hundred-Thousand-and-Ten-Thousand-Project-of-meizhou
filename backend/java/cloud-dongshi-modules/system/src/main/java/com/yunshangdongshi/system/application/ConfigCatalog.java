package com.yunshangdongshi.system.application;

import java.util.List;
import java.util.Optional;

final class ConfigCatalog {
    private static final List<SupportedConfig> SUPPORTED = List.of(
            new SupportedConfig(
                    "freight.flat_amount",
                    "PLATFORM",
                    "NUMBER",
                    "FREIGHT",
                    "GAP-008",
                    "固定运费金额",
                    "仅支持固定运费与完整省市区配送范围；任一缺失时不得生成收费金额"
            ),
            new SupportedConfig(
                    "freight.delivery_scope",
                    "PLATFORM",
                    "JSON",
                    "FREIGHT",
                    "GAP-008",
                    "配送范围",
                    "仅支持完整省、市、区县精确匹配；其他配送和计费算法继续受 GAP-008"
            ),
            new SupportedConfig(
                    "logistics.urge_interval_minutes",
                    "PLATFORM",
                    "NUMBER",
                    "LOGISTICS",
                    "GAP-009",
                    "催件重复提交间隔",
                    "为空或 0 时不限频；是否启用生产规则仍受业务配置边界约束"
            )
    );

    private static final List<UnconfirmedBoundary> UNCONFIRMED = List.of(
            boundary(
                    "FREIGHT",
                    "GAP-008",
                    "重量/件数运费公式",
                    "算法和收费参数未确认，禁止生成虚构收费金额"
            ),
            boundary(
                    "FREIGHT",
                    "GAP-008",
                    "地图选点与合并计费",
                    "配送范围和合并计算规则未确认，保持禁用"
            ),
            boundary(
                    "POINTS",
                    "GAP-013",
                    "积分获取与兑换规则",
                    "比例、基数和车型优惠上限未提供，不自动发放或抵扣"
            ),
            boundary(
                    "POINTS",
                    "GAP-013",
                    "积分人工调整与审批",
                    "审批和扣减节点未确认，保持人工处理边界"
            ),
            boundary(
                    "TEACHER_WALLET",
                    "GAP-011",
                    "虚拟币纠正/扣减审批阈值",
                    "固定金额阈值和审批模式未确认，当前不按阈值自动放行"
            ),
            boundary(
                    "TEACHER_WALLET",
                    "GAP-011",
                    "虚拟币异常大额判定",
                    "异常大额规则未确认，不自动判定或自动处理"
            ),
            boundary(
                    "TEACHER_WALLET",
                    "GAP-011",
                    "虚拟币 Excel 模板与最终报表维度",
                    "模板格式和最终报表维度未确认，保持人工模板边界"
            ),
            boundary(
                    "PAYMENT_SETTLEMENT",
                    "GAP-006",
                    "真实支付商户与结算账户",
                    "服务商/二级商户准入未完成，真实支付保持关闭"
            ),
            boundary(
                    "PAYMENT_SETTLEMENT",
                    "GAP-007",
                    "自动结算、划扣与冲正",
                    "自动资金动作未确认，平台不实时扣款或自动结算"
            ),
            boundary(
                    "PAYMENT_SETTLEMENT",
                    "GAP-007",
                    "舍入、手续费、跨月与坏账",
                    "正式财务口径未确认，佣金保持未舍入和待人工确认"
            ),
            boundary(
                    "PAYMENT_SETTLEMENT",
                    "GAP-021",
                    "发票、税务与会计凭证",
                    "正式会计和税务规则未确认，不生成凭证或净利润结论"
            )
    );

    private static final List<String> UNCONFIRMED_PREFIXES = List.of(
            "points.",
            "payment.settlement.",
            "payment.accounting.",
            "wallet.correction.",
            "wallet.exception.",
            "wallet.report.",
            "freight.weight.",
            "freight.combined.",
            "freight.map."
    );

    private ConfigCatalog() {
    }

    static Optional<SupportedConfig> supported(String key) {
        return SUPPORTED.stream()
                .filter(definition -> definition.configKey().equals(key))
                .findFirst();
    }

    static boolean reservedUnconfirmed(String key) {
        return UNCONFIRMED_PREFIXES.stream().anyMatch(key::startsWith);
    }

    static List<SupportedConfig> supportedConfigs() {
        return SUPPORTED;
    }

    static List<UnconfirmedBoundary> unconfirmedBoundaries() {
        return UNCONFIRMED;
    }

    private static UnconfirmedBoundary boundary(
            String domain,
            String gapCode,
            String name,
            String message
    ) {
        return new UnconfirmedBoundary(domain, gapCode, name, message);
    }

    record SupportedConfig(
            String configKey,
            String scopeType,
            String configType,
            String domain,
            String gapCode,
            String name,
            String boundaryMessage
    ) {
    }

    record UnconfirmedBoundary(
            String domain,
            String gapCode,
            String name,
            String boundaryMessage
    ) {
    }
}
