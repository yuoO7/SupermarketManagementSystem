package org.jeecg.modules.supermarket.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.dto.*;
import org.jeecg.modules.supermarket.entity.*;
import org.jeecg.modules.supermarket.mapper.*;
import org.jeecg.modules.supermarket.service.SalesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import java.math.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SalesServiceImpl extends ServiceImpl<SaleOutOrderMapper, SaleOutOrder> implements SalesService {
    private static final String DRAFT = "DRAFT", SUBMITTED = "SUBMITTED", COMPLETED = "COMPLETED",
                                REJECTED = "REJECTED";
    private final SaleOutOrderItemMapper itemMapper;
    private final SaleReturnOrderMapper returnMapper;
    private final SaleReturnOrderItemMapper returnItemMapper;
    private final ProductMapper productMapper;
    private final MemberMapper memberMapper;
    private final InventoryBatchMapper batchMapper;
    private final InventoryLedgerMapper ledgerMapper;
    @Autowired
    private MemberPointsFlowMapper pointsFlowMapper;

    public SalesServiceImpl(SaleOutOrderItemMapper itemMapper,
            SaleReturnOrderMapper returnMapper,
            SaleReturnOrderItemMapper returnItemMapper,
            ProductMapper productMapper,
            MemberMapper memberMapper,
            InventoryBatchMapper batchMapper,
            InventoryLedgerMapper ledgerMapper) {
        this.itemMapper = itemMapper;
        this.returnMapper = returnMapper;
        this.returnItemMapper = returnItemMapper;
        this.productMapper = productMapper;
        this.memberMapper = memberMapper;
        this.batchMapper = batchMapper;
        this.ledgerMapper = ledgerMapper;
    }

    public IPage<SaleOutOrder> pageOrders(Page<SaleOutOrder> page, SaleOutOrder f) {
        LambdaQueryWrapper<SaleOutOrder> q = new LambdaQueryWrapper<>();
        if (f != null) {
            q.like(StringUtils.hasText(f.getOrderNo()), SaleOutOrder::getOrderNo, f.getOrderNo())
                    .eq(StringUtils.hasText(f.getMemberId()), SaleOutOrder::getMemberId, f.getMemberId())
                    .eq(StringUtils.hasText(f.getStatus()), SaleOutOrder::getStatus, f.getStatus());
        }
        IPage<SaleOutOrder> result = page(page, q.orderByDesc(SaleOutOrder::getSaleTime));
        Map<String, BigDecimal> returned = new HashMap<>();
        for (Map<String, Object> row : returnItemMapper.sumReturnedBySaleOrder()) {
            Object id = row.get("saleOutOrderId"), qty = row.get("returnedQuantity");
            if (id != null && qty != null)
                returned.put(String.valueOf(id), new BigDecimal(qty.toString()));
        }
        for (SaleOutOrder o : result.getRecords()) {
            BigDecimal r = returned.getOrDefault(o.getId(), BigDecimal.ZERO);
            BigDecimal total = o.getTotalQuantity() == null ? BigDecimal.ZERO : o.getTotalQuantity();
            o.setReturnStatus(r.signum() == 0 ? "NONE" : r.compareTo(total) >= 0 ? "FULL" : "PARTIAL");
        }
        return result;
    }

    public SaleOrderDetail detail(String id) {
        SaleOutOrder o = getById(id);
        if (o == null)
            throw new JeecgBootException("销售出库单不存在");
        return new SaleOrderDetail(o, saleItems(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public String saveDraft(SaleOrderRequest req, boolean canChangePrice, String operator) {
        if (req == null || req.getOrder() == null)
            throw new JeecgBootException("销售出库单不能为空");
        SaleOutOrder o = req.getOrder();
        boolean edit = StringUtils.hasText(o.getId());
        if (edit) {
            SaleOutOrder old = baseMapper.selectForUpdate(o.getId());
            if (old == null)
                throw new JeecgBootException("销售出库单不存在");
            if (!DRAFT.equals(old.getStatus()) && !REJECTED.equals(old.getStatus()))
                throw new JeecgBootException("只有草稿或已驳回销售单可以修改");
            o.setOrderNo(old.getOrderNo());
            o.setStatus(DRAFT);
            o.setTenantId(old.getTenantId());
            o.setSaleTime(old.getSaleTime());
        } else {
            o.setId(IdWorker.getIdStr());
            o.setOrderNo(number("SO"));
            o.setStatus(DRAFT);
            o.setTenantId(o.getTenantId() == null ? 0 : o.getTenantId());
            o.setSaleTime(o.getSaleTime() == null ? new Date() : o.getSaleTime());
        }
        validateMember(o.getMemberId());
        PriceValidation validated = validateSaleItems(req.getItems(), o.getId(), o.getTenantId(),
                StringUtils.hasText(o.getMemberId()), canChangePrice);
        List<SaleOutOrderItem> lines = validated.items();
        if (validated.priceChanged()) {
            if (!StringUtils.hasText(req.getPriceChangeReason()))
                throw new JeecgBootException("店长改价必须填写改价原因");
            o.setRemark(appendRemark(
                    o.getRemark(), "改价：" + req.getPriceChangeReason() + "（" + operator + "）"));
        }
        o.setTotalQuantity(sumQty(lines));
        o.setTotalAmount(
                lines.stream().map(SaleOutOrderItem::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
        o.setCompletedBy(null);
        o.setCompletedTime(null);
        if (edit) {
            updateById(o);
            itemMapper.deleteByOrderIdPhysical(o.getId());
        } else
            save(o);
        lines.forEach(itemMapper::insert);
        return o.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void submit(String id) {
        SaleOutOrder o = baseMapper.selectForUpdate(id);
        if (o == null)
            throw new JeecgBootException("销售出库单不存在");
        if (!DRAFT.equals(o.getStatus()))
            throw new JeecgBootException("只有草稿销售单可以提交");
        o.setStatus(SUBMITTED);
        updateById(o);
    }

    @Transactional(rollbackFor = Exception.class)
    public void reject(String id, String operator, String reason) {
        SaleOutOrder o = baseMapper.selectForUpdate(id);
        if (o == null)
            throw new JeecgBootException("销售出库单不存在");
        if (!SUBMITTED.equals(o.getStatus()))
            throw new JeecgBootException("只有待审核销售单可以驳回");
        if (!StringUtils.hasText(reason))
            throw new JeecgBootException("请填写驳回原因");
        o.setStatus(REJECTED);
        o.setCompletedBy(operator);
        o.setCompletedTime(new Date());
        o.setRemark(appendRemark(o.getRemark(), "驳回：" + reason));
        updateById(o);
    }

    @Transactional(rollbackFor = Exception.class)
    public void audit(String id, String operator) {
        SaleOutOrder o = baseMapper.selectForUpdate(id);
        if (o == null)
            throw new JeecgBootException("销售出库单不存在");
        if (COMPLETED.equals(o.getStatus()))
            throw new JeecgBootException("销售出库单已审核，不能重复审核");
        if (!SUBMITTED.equals(o.getStatus()))
            throw new JeecgBootException("只有待审核销售单可以审核");
        List<SaleOutOrderItem> lines = saleItems(id);
        if (lines.isEmpty())
            throw new JeecgBootException("销售出库明细为空");
        Map<String, List<InventoryBatch>> locked = new LinkedHashMap<>();
        for (String productId : lines.stream().map(SaleOutOrderItem::getProductId).sorted().toList()) {
            List<InventoryBatch> batches = batchMapper.selectFefoForUpdate(o.getTenantId(), productId);
            BigDecimal available = batches.stream()
                                           .map(InventoryBatch::getAvailableQuantity)
                                           .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal need = lines.stream()
                                      .filter(v -> productId.equals(v.getProductId()))
                                      .map(SaleOutOrderItem::getQuantity)
                                      .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (available.compareTo(need) < 0)
                throw new JeecgBootException(
                        productName(productId) + "库存不足，需要" + need + "，可用" + available);
            locked.put(productId, batches);
        }
        Date now = new Date();
        for (SaleOutOrderItem line : lines) {
            BigDecimal remain = line.getQuantity(), cost = BigDecimal.ZERO;
            for (InventoryBatch b : locked.get(line.getProductId())) {
                if (remain.signum() == 0)
                    break;
                BigDecimal take = b.getAvailableQuantity().min(remain);
                if (take.signum() == 0)
                    continue;
                b.setAvailableQuantity(b.getAvailableQuantity().subtract(take));
                batchMapper.updateById(b);
                BigDecimal amount = take.multiply(b.getUnitCost()).setScale(2, RoundingMode.HALF_UP);
                cost = cost.add(amount);
                ledger(o, line, b, take.negate(), amount.negate(), now, operator, "销售出库");
                remain = remain.subtract(take);
            }
            line.setCostAmount(cost);
            line.setUnitCost(cost.divide(line.getQuantity(), 2, RoundingMode.HALF_UP));
            itemMapper.updateById(line);
        }
        if (StringUtils.hasText(o.getMemberId())) {
            Member m = memberMapper.selectForUpdate(o.getMemberId());
            if (m == null || !Integer.valueOf(1).equals(m.getStatus()))
                throw new JeecgBootException("关联会员不存在或已停用");
            m.setTotalConsumption(zero(m.getTotalConsumption()).add(o.getTotalAmount()));
            int points = pointsOf(o.getTotalAmount());
            int after = (m.getPoints() == null ? 0 : m.getPoints()) + points;
            m.setPoints(after);
            memberMapper.updateById(m);
            if (points > 0)
                pointsFlow(o.getMemberId(), "EARN", o.getId(), points, after, now, operator,
                        "销售消费，原单" + o.getOrderNo(), m.getTenantId());
        }
        o.setStatus(COMPLETED);
        o.setCompletedBy(operator);
        o.setCompletedTime(now);
        updateById(o);
    }

    public IPage<SaleReturnOrder> pageReturns(Page<SaleReturnOrder> page, String saleId) {
        return returnMapper.selectPage(page,
                new LambdaQueryWrapper<SaleReturnOrder>()
                        .eq(StringUtils.hasText(saleId), SaleReturnOrder::getSaleOutOrderId, saleId)
                        .orderByDesc(SaleReturnOrder::getReturnTime));
    }

    public SaleReturnDetail returnDetail(String id) {
        SaleReturnOrder o = returnMapper.selectById(id);
        if (o == null)
            throw new JeecgBootException("销售退回单不存在");
        return new SaleReturnDetail(o, returnItems(id));
    }

    @Transactional(rollbackFor = Exception.class)
    public String saveReturnDraft(SaleReturnRequest req) {
        if (req == null || req.getOrder() == null || !StringUtils.hasText(req.getOrder().getSaleOutOrderId()))
            throw new JeecgBootException("原销售出库单不能为空");
        SaleReturnOrder r = req.getOrder();
        SaleOutOrder sale = baseMapper.selectForUpdate(r.getSaleOutOrderId());
        if (sale == null || !COMPLETED.equals(sale.getStatus()))
            throw new JeecgBootException("只有已完成销售出库单可以退回");
        boolean edit = StringUtils.hasText(r.getId());
        if (!StringUtils.hasText(r.getRemark()))
            throw new JeecgBootException("销售退回必须填写退回原因");
        if (!StringUtils.hasText(r.getRemark()))
            throw new JeecgBootException("销售退回必须填写退回原因");
        if (edit) {
            SaleReturnOrder old = returnMapper.selectForUpdate(r.getId());
            if (old == null)
                throw new JeecgBootException("销售退回单不存在");
            if (!DRAFT.equals(old.getStatus()) && !REJECTED.equals(old.getStatus()))
                throw new JeecgBootException("只有草稿或已驳回退回单可以修改");
            if (!sale.getId().equals(old.getSaleOutOrderId()))
                throw new JeecgBootException("不能修改退回单的原销售单");
            r.setReturnNo(old.getReturnNo());
            r.setReturnTime(old.getReturnTime());
            r.setTenantId(old.getTenantId());
            r.setStatus(DRAFT);
        } else {
            r.setId(IdWorker.getIdStr());
            r.setReturnNo(number("SR"));
            r.setReturnTime(r.getReturnTime() == null ? new Date() : r.getReturnTime());
            r.setTenantId(sale.getTenantId());
            r.setStatus(DRAFT);
        }
        r.setMemberId(sale.getMemberId());
        Map<String, SaleOutOrderItem> originals =
                saleItems(sale.getId())
                        .stream()
                        .collect(Collectors.toMap(SaleOutOrderItem::getId, Function.identity()));
        if (req.getItems() == null || req.getItems().isEmpty())
            throw new JeecgBootException("退回单至少需要一条明细");
        Set<String> seen = new HashSet<>();
        List<SaleReturnOrderItem> split = new ArrayList<>();
        int lineNo = 1;
        for (SaleReturnRequest.Item requested : req.getItems()) {
            SaleOutOrderItem original = originals.get(requested.getSaleOutOrderItemId());
            if (original == null || !seen.add(original.getId()))
                throw new JeecgBootException("退回明细与原销售单不匹配或重复");
            positive(requested.getReturnQuantity(), "退回数量");
            BigDecimal prior = returnedQuantity(original.getId(), edit ? r.getId() : null);
            if (prior.add(requested.getReturnQuantity()).compareTo(original.getQuantity()) > 0)
                throw new JeecgBootException(
                        productName(original.getProductId()) + "累计退回数量不能超过原销售数量");
            BigDecimal remaining = requested.getReturnQuantity();
            Map<String, BigDecimal> priorByBatch = returnedByBatch(original.getId(), edit ? r.getId() : null);
            for (InventoryLedger allocation :
                    ledgerMapper.selectSaleAllocations(sale.getId(), original.getProductId())) {
                if (remaining.signum() == 0)
                    break;
                BigDecimal sold = allocation.getQuantityChange().abs(),
                           already = priorByBatch.getOrDefault(allocation.getBatchNo(), BigDecimal.ZERO),
                           available = sold.subtract(already).max(BigDecimal.ZERO),
                           take = available.min(remaining);
                if (take.signum() == 0)
                    continue;
                SaleReturnOrderItem x = new SaleReturnOrderItem();
                x.setId(IdWorker.getIdStr());
                x.setSaleReturnOrderId(r.getId());
                x.setSaleOutOrderItemId(original.getId());
                x.setLineNo(lineNo++);
                x.setProductId(original.getProductId());
                x.setReturnQuantity(take);
                x.setUnitPrice(original.getUnitPrice());
                x.setUnitCost(allocation.getUnitCost());
                x.setRefundAmount(take.multiply(original.getUnitPrice()).setScale(2, RoundingMode.HALF_UP));
                x.setBatchNo(allocation.getBatchNo());
                x.setTenantId(r.getTenantId());
                split.add(x);
                remaining = remaining.subtract(take);
            }
            if (remaining.signum() > 0)
                throw new JeecgBootException("原销售批次流水不完整，无法退回");
        }
        r.setTotalQuantity(split.stream()
                        .map(SaleReturnOrderItem::getReturnQuantity)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
        r.setRefundAmount(split.stream()
                        .map(SaleReturnOrderItem::getRefundAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
        r.setCompletedBy(null);
        r.setCompletedTime(null);
        if (edit) {
            returnMapper.updateById(r);
            returnItemMapper.deleteByOrderIdPhysical(r.getId());
        } else
            returnMapper.insert(r);
        split.forEach(returnItemMapper::insert);
        return r.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void submitReturn(String id) {
        SaleReturnOrder r = returnMapper.selectForUpdate(id);
        if (r == null)
            throw new JeecgBootException("销售退回单不存在");
        if (!DRAFT.equals(r.getStatus()))
            throw new JeecgBootException("只有草稿退回单可以提交");
        SaleOutOrder sale = baseMapper.selectForUpdate(r.getSaleOutOrderId());
        if (sale == null || !COMPLETED.equals(sale.getStatus()))
            throw new JeecgBootException("原销售出库单状态异常");
        Map<String, SaleOutOrderItem> originals =
                saleItems(sale.getId())
                        .stream()
                        .collect(Collectors.toMap(SaleOutOrderItem::getId, Function.identity()));
        Map<String, BigDecimal> current = returnItems(id).stream().collect(
                Collectors.groupingBy(SaleReturnOrderItem::getSaleOutOrderItemId,
                        Collectors.reducing(
                                BigDecimal.ZERO, SaleReturnOrderItem::getReturnQuantity, BigDecimal::add)));
        for (Map.Entry<String, BigDecimal> e : current.entrySet()) {
            SaleOutOrderItem original = originals.get(e.getKey());
            if (original == null
                    || returnedQuantity(e.getKey(), id).add(e.getValue()).compareTo(original.getQuantity())
                            > 0)
                throw new JeecgBootException("累计退回数量超过原销售数量，请刷新后重试");
        }
        r.setStatus(SUBMITTED);
        returnMapper.updateById(r);
    }

    @Transactional(rollbackFor = Exception.class)
    public void rejectReturn(String id, String operator, String reason) {
        SaleReturnOrder r = returnMapper.selectForUpdate(id);
        if (r == null)
            throw new JeecgBootException("销售退回单不存在");
        if (!SUBMITTED.equals(r.getStatus()))
            throw new JeecgBootException("只有待审核退回单可以驳回");
        if (!StringUtils.hasText(reason))
            throw new JeecgBootException("请填写驳回原因");
        r.setStatus(REJECTED);
        r.setCompletedBy(operator);
        r.setCompletedTime(new Date());
        r.setRemark(appendRemark(r.getRemark(), "驳回：" + reason));
        returnMapper.updateById(r);
    }

    @Transactional(rollbackFor = Exception.class)
    public void auditReturn(String id, String operator) {
        SaleReturnOrder r = returnMapper.selectForUpdate(id);
        if (r == null)
            throw new JeecgBootException("销售退回单不存在");
        if (COMPLETED.equals(r.getStatus()))
            throw new JeecgBootException("销售退回单已审核，不能重复审核");
        if (!SUBMITTED.equals(r.getStatus()))
            throw new JeecgBootException("只有待审核退回单可以审核");
        SaleOutOrder sale = baseMapper.selectForUpdate(r.getSaleOutOrderId());
        if (sale == null || !COMPLETED.equals(sale.getStatus()))
            throw new JeecgBootException("原销售出库单状态异常");
        Date now = new Date();
        for (SaleReturnOrderItem line : returnItems(id)) {
            InventoryBatch b =
                    batchMapper.selectForUpdate(r.getTenantId(), line.getProductId(), line.getBatchNo());
            if (b == null)
                throw new JeecgBootException("原销售批次不存在：" + line.getBatchNo());
            b.setAvailableQuantity(b.getAvailableQuantity().add(line.getReturnQuantity()));
            batchMapper.updateById(b);
            InventoryLedger l = new InventoryLedger();
            l.setId(IdWorker.getIdStr());
            l.setFlowNo(number("IL"));
            l.setProductId(line.getProductId());
            l.setBatchId(b.getId());
            l.setBatchNo(b.getBatchNo());
            l.setBusinessType("SALE_RETURN");
            l.setBusinessId(r.getId());
            l.setBusinessNo(r.getReturnNo());
            l.setQuantityChange(line.getReturnQuantity());
            l.setBalanceQuantity(batchMapper.sumAvailable(r.getTenantId(), line.getProductId()));
            l.setUnitCost(line.getUnitCost());
            l.setAmountChange(
                    line.getReturnQuantity().multiply(line.getUnitCost()).setScale(2, RoundingMode.HALF_UP));
            l.setOccurredTime(now);
            l.setOperator(operator);
            l.setRemark("销售退回，原单" + sale.getOrderNo());
            l.setTenantId(r.getTenantId());
            ledgerMapper.insert(l);
        }
        if (StringUtils.hasText(r.getMemberId())) {
            Member m = memberMapper.selectForUpdate(r.getMemberId());
            if (m != null) {
                m.setTotalConsumption(
                        zero(m.getTotalConsumption()).subtract(r.getRefundAmount()).max(BigDecimal.ZERO));
                int points = pointsOf(r.getRefundAmount());
                int before = m.getPoints() == null ? 0 : m.getPoints();
                int after = Math.max(0, before - points);
                m.setPoints(after);
                memberMapper.updateById(m);
                if (after != before)
                    pointsFlow(r.getMemberId(), "REFUND", r.getId(), after - before, after, now, operator,
                            "销售退回，原单" + sale.getOrderNo(), m.getTenantId());
            }
        }
        r.setStatus(COMPLETED);
        r.setCompletedBy(operator);
        r.setCompletedTime(now);
        returnMapper.updateById(r);
    }

    private PriceValidation validateSaleItems(List<SaleOutOrderItem> values,
            String orderId,
            Integer tenantId,
            boolean memberSale,
            boolean canChangePrice) {
        if (values == null || values.isEmpty())
            throw new JeecgBootException("销售单至少需要一条明细");
        Set<String> products = new HashSet<>();
        List<SaleOutOrderItem> out = new ArrayList<>();
        int n = 1;
        boolean changed = false;
        for (SaleOutOrderItem x : values) {
            if (!StringUtils.hasText(x.getProductId()) || !products.add(x.getProductId()))
                throw new JeecgBootException("销售商品不能为空或重复");
            Product p = productMapper.selectById(x.getProductId());
            if (p == null || !Integer.valueOf(1).equals(p.getStatus()))
                throw new JeecgBootException("商品不存在或已停用");
            positive(x.getQuantity(), "销售数量");
            BigDecimal standard =
                    memberSale && p.getMemberPrice() != null ? p.getMemberPrice() : p.getSalePrice();
            if (standard == null)
                throw new JeecgBootException(p.getProductName() + "未设置销售价格");
            if (x.getUnitPrice() == null)
                x.setUnitPrice(standard);
            if (x.getUnitPrice().signum() < 0)
                throw new JeecgBootException("销售单价不能为负数");
            if (x.getUnitPrice().compareTo(standard) != 0) {
                if (!canChangePrice)
                    throw new JeecgBootException("无改价权限，商品必须使用系统销售价");
                changed = true;
            }
            x.setId(IdWorker.getIdStr());
            x.setSaleOutOrderId(orderId);
            x.setLineNo(n++);
            x.setUnitCost(BigDecimal.ZERO);
            x.setCostAmount(BigDecimal.ZERO);
            x.setAmount(x.getQuantity().multiply(x.getUnitPrice()).setScale(2, RoundingMode.HALF_UP));
            x.setTenantId(tenantId);
            out.add(x);
        }
        return new PriceValidation(out, changed);
    }

    private record PriceValidation(List<SaleOutOrderItem> items, boolean priceChanged) {
    }

    private void ledger(SaleOutOrder o,
            SaleOutOrderItem line,
            InventoryBatch b,
            BigDecimal qty,
            BigDecimal amount,
            Date now,
            String operator,
            String remark) {
        InventoryLedger l = new InventoryLedger();
        l.setId(IdWorker.getIdStr());
        l.setFlowNo(number("IL"));
        l.setProductId(line.getProductId());
        l.setBatchId(b.getId());
        l.setBatchNo(b.getBatchNo());
        l.setBusinessType("SALE_OUT");
        l.setBusinessId(o.getId());
        l.setBusinessNo(o.getOrderNo());
        l.setQuantityChange(qty);
        l.setBalanceQuantity(batchMapper.sumAvailable(o.getTenantId(), line.getProductId()));
        l.setUnitCost(b.getUnitCost());
        l.setAmountChange(amount);
        l.setOccurredTime(now);
        l.setOperator(operator);
        l.setRemark(remark);
        l.setTenantId(o.getTenantId());
        ledgerMapper.insert(l);
    }

    private List<SaleOutOrderItem> saleItems(String id) {
        return itemMapper.selectList(new LambdaQueryWrapper<SaleOutOrderItem>()
                        .eq(SaleOutOrderItem::getSaleOutOrderId, id)
                        .orderByAsc(SaleOutOrderItem::getLineNo));
    }

    private List<SaleReturnOrderItem> returnItems(String id) {
        return returnItemMapper.selectList(new LambdaQueryWrapper<SaleReturnOrderItem>()
                        .eq(SaleReturnOrderItem::getSaleReturnOrderId, id)
                        .orderByAsc(SaleReturnOrderItem::getLineNo));
    }

    private BigDecimal returnedQuantity(String saleItemId, String exclude) {
        return returnItemMapper
                .selectList(new LambdaQueryWrapper<SaleReturnOrderItem>()
                                .eq(SaleReturnOrderItem::getSaleOutOrderItemId, saleItemId)
                                .ne(StringUtils.hasText(exclude), SaleReturnOrderItem::getSaleReturnOrderId,
                                        exclude)
                                .inSql(SaleReturnOrderItem::getSaleReturnOrderId,
                                        "select id from sm_sale_return_order where status in ('SUBMITTED','COMPLETED') and del_flag=0"))
                .stream()
                .map(SaleReturnOrderItem::getReturnQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Map<String, BigDecimal> returnedByBatch(String saleItemId, String exclude) {
        return returnItemMapper
                .selectList(new LambdaQueryWrapper<SaleReturnOrderItem>()
                                .eq(SaleReturnOrderItem::getSaleOutOrderItemId, saleItemId)
                                .ne(StringUtils.hasText(exclude), SaleReturnOrderItem::getSaleReturnOrderId,
                                        exclude)
                                .inSql(SaleReturnOrderItem::getSaleReturnOrderId,
                                        "select id from sm_sale_return_order where status in ('SUBMITTED','COMPLETED') and del_flag=0"))
                .stream()
                .collect(Collectors.groupingBy(SaleReturnOrderItem::getBatchNo,
                        Collectors.reducing(
                                BigDecimal.ZERO, SaleReturnOrderItem::getReturnQuantity, BigDecimal::add)));
    }

    private void validateMember(String id) {
        if (!StringUtils.hasText(id))
            return;
        Member m = memberMapper.selectById(id);
        if (m == null || !Integer.valueOf(1).equals(m.getStatus()))
            throw new JeecgBootException("会员不存在或已停用");
    }

    private int pointsOf(BigDecimal amount) {
        return amount == null ? 0 : amount.setScale(0, RoundingMode.DOWN).intValue();
    }

    private void pointsFlow(String memberId,
            String type,
            String businessId,
            int change,
            int after,
            Date now,
            String operator,
            String remark,
            Integer tenantId) {
        MemberPointsFlow f = new MemberPointsFlow();
        f.setId(IdWorker.getIdStr());
        f.setFlowNo(number("MP"));
        f.setMemberId(memberId);
        f.setBusinessType(type);
        f.setBusinessId(businessId);
        f.setPointsChange(change);
        f.setPointsAfter(after);
        f.setOccurredTime(now);
        f.setOperator(operator);
        f.setRemark(remark);
        f.setTenantId(tenantId);
        pointsFlowMapper.insert(f);
    }

    private String productName(String id) {
        Product p = productMapper.selectById(id);
        return p == null ? id : p.getProductName();
    }

    private BigDecimal sumQty(List<SaleOutOrderItem> l) {
        return l.stream().map(SaleOutOrderItem::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal zero(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private void positive(BigDecimal v, String name) {
        if (v == null || v.signum() <= 0)
            throw new JeecgBootException(name + "必须大于0");
    }

    private String appendRemark(String a, String b) {
        return StringUtils.hasText(a) ? a + "；" + b : b;
    }

    private String number(String p) {
        return p + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + IdWorker.getIdStr().substring(10);
    }
}
