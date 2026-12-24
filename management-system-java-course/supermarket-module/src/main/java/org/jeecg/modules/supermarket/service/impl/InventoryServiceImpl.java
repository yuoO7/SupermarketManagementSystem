package org.jeecg.modules.supermarket.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.dto.*;
import org.jeecg.modules.supermarket.entity.*;
import org.jeecg.modules.supermarket.mapper.*;
import org.jeecg.modules.supermarket.service.InventoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.math.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
@Service
public class InventoryServiceImpl implements InventoryService {
    private static final String DRAFT = "DRAFT", STOCKTAKING = "STOCKTAKING", SUBMITTED = "SUBMITTED",
                                COMPLETED = "COMPLETED", REJECTED = "REJECTED", CANCELLED = "CANCELLED";
    private final ProductMapper products;
    private final InventoryBatchMapper batches;
    private final InventoryLedgerMapper ledgers;
    private final LossOrderMapper losses;
    private final LossOrderItemMapper lossItems;
    private final StocktakeMapper stocktakes;
    private final StocktakeItemMapper stocktakeItems;
    private final StockAdjustmentMapper adjustments;
    private final StockAdjustmentItemMapper adjustmentItems;

    public InventoryServiceImpl(ProductMapper products,
            InventoryBatchMapper batches,
            InventoryLedgerMapper ledgers,
            LossOrderMapper losses,
            LossOrderItemMapper lossItems,
            StocktakeMapper stocktakes,
            StocktakeItemMapper stocktakeItems,
            StockAdjustmentMapper adjustments,
            StockAdjustmentItemMapper adjustmentItems) {
        this.products = products;
        this.batches = batches;
        this.ledgers = ledgers;
        this.losses = losses;
        this.lossItems = lossItems;
        this.stocktakes = stocktakes;
        this.stocktakeItems = stocktakeItems;
        this.adjustments = adjustments;
        this.adjustmentItems = adjustmentItems;
    }

    public IPage<InventorySummary> summaries(Page<InventorySummary> page,
            String keyword,
            String categoryId,
            String warningType,
            int expiryDays) {
        List<Product> ps = products.selectList(new LambdaQueryWrapper<Product>()
                        .eq(Product::getStatus, 1)
                        .eq(StringUtils.hasText(categoryId), Product::getCategoryId, categoryId)
                        .and(StringUtils.hasText(keyword),
                                q -> q.like(Product::getProductName, keyword)
                                        .or()
                                        .like(Product::getBarcode, keyword))
                        .orderByAsc(Product::getProductName));
        List<InventorySummary> all = new ArrayList<>();
        for (Product p : ps) {
            List<InventoryBatchView> bs = batches.selectBatchViews(p.getId(), null, null, expiryDays);
            InventorySummary v = new InventorySummary();
            v.setProductId(p.getId());
            v.setProductName(p.getProductName());
            v.setBarcode(p.getBarcode());
            v.setCategoryId(p.getCategoryId());
            v.setWarningStock(zero(p.getWarningStock()));
            v.setTotalQuantity(bs.stream()
                            .map(InventoryBatchView::getAvailableQuantity)
                            .reduce(BigDecimal.ZERO, BigDecimal::add));
            v.setInventoryAmount(bs.stream()
                            .map(InventoryBatchView::getInventoryAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add));
            v.setBatchCount(bs.size());
            v.setNearestExpiryDate(bs.stream()
                            .filter(b -> b.getAvailableQuantity().signum() > 0)
                            .map(InventoryBatchView::getExpiryDate)
                            .filter(Objects::nonNull)
                            .min(LocalDate::compareTo)
                            .orElse(null));
            v.setWarningType(v.getTotalQuantity().compareTo(v.getWarningStock()) <= 0 ? "LOW" : "NORMAL");
            if (!StringUtils.hasText(warningType) || warningType.equals(v.getWarningType()))
                all.add(v);
        }
        long from = Math.min((page.getCurrent() - 1) * page.getSize(), all.size()),
             to = Math.min(from + page.getSize(), all.size());
        page.setTotal(all.size());
        page.setRecords(all.subList((int) from, (int) to));
        return page;
    }

    public List<InventoryBatchView> batches(
            String productId, String keyword, String warningType, int expiryDays) {
        return batches.selectBatchViews(productId, keyword, warningType, expiryDays);
    }

    public IPage<LossOrder> losses(Page<LossOrder> p, String status) {
        return losses.selectPage(p,
                new LambdaQueryWrapper<LossOrder>()
                        .eq(StringUtils.hasText(status), LossOrder::getStatus, status)
                        .orderByDesc(LossOrder::getLossDate));
    }

    public LossOrderDetail lossDetail(String id) {
        LossOrder o = losses.selectById(id);
        if (o == null)
            throw err("报损单不存在");
        return new LossOrderDetail(o,
                lossItems.selectList(new LambdaQueryWrapper<LossOrderItem>()
                                .eq(LossOrderItem::getLossOrderId, id)
                                .orderByAsc(LossOrderItem::getLineNo)));
    }

    @Transactional(rollbackFor = Exception.class)
    public String saveLoss(LossOrderRequest req) {
        if (req == null || req.getOrder() == null || req.getItems() == null || req.getItems().isEmpty())
            throw err("报损单和明细不能为空");
        LossOrder o = req.getOrder();
        boolean edit = StringUtils.hasText(o.getId());
        if (edit) {
            LossOrder old = losses.selectForUpdate(o.getId());
            if (old == null || !(DRAFT.equals(old.getStatus()) || REJECTED.equals(old.getStatus())))
                throw err("只有草稿或已驳回报损单可以修改");
            o.setLossNo(old.getLossNo());
            o.setTenantId(old.getTenantId());
            o.setLossDate(old.getLossDate());
            lossItems.delete(
                    new LambdaQueryWrapper<LossOrderItem>().eq(LossOrderItem::getLossOrderId, o.getId()));
        } else {
            o.setId(IdWorker.getIdStr());
            o.setLossNo(number("LS"));
            o.setTenantId(0);
            o.setLossDate(new Date());
        }
        if (!Set.of("EXPIRED", "DAMAGED", "OTHER").contains(o.getReasonType()))
            throw err("报损原因不正确");
        o.setStatus(DRAFT);
        o.setApprovedBy(null);
        o.setApprovedTime(null);
        BigDecimal qty = BigDecimal.ZERO, cost = BigDecimal.ZERO;
        Set<String> seen = new HashSet<>();
        int line = 1;
        for (LossOrderRequest.Item x : req.getItems()) {
            positive(x.getQuantity(), "报损数量");
            if (!seen.add(x.getBatchId()))
                throw err("同一批次不能重复报损");
            InventoryBatch b = batches.selectById(x.getBatchId());
            if (b == null)
                throw err("库存批次不存在");
            if (x.getQuantity().compareTo(b.getAvailableQuantity()) > 0)
                throw err("批次" + b.getBatchNo() + "报损数量超过可用库存");
            LossOrderItem i = new LossOrderItem();
            i.setId(IdWorker.getIdStr());
            i.setLossOrderId(o.getId());
            i.setLineNo(line++);
            i.setProductId(b.getProductId());
            i.setBatchId(b.getId());
            i.setQuantity(x.getQuantity());
            i.setUnitCost(b.getUnitCost());
            i.setCostAmount(x.getQuantity().multiply(b.getUnitCost()).setScale(2, RoundingMode.HALF_UP));
            i.setRemark(x.getRemark());
            i.setTenantId(o.getTenantId());
            lossItems.insert(i);
            qty = qty.add(i.getQuantity());
            cost = cost.add(i.getCostAmount());
        }
        o.setTotalQuantity(qty);
        o.setTotalCost(cost);
        if (edit)
            losses.updateById(o);
        else
            losses.insert(o);
        return o.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void submitLoss(String id) {
        LossOrder o = losses.selectForUpdate(id);
        if (o == null || !(DRAFT.equals(o.getStatus()) || REJECTED.equals(o.getStatus())))
            throw err("只有草稿或已驳回报损单可以提交");
        o.setStatus(SUBMITTED);
        losses.updateById(o);
    }

    @Transactional(rollbackFor = Exception.class)
    public void rejectLoss(String id, String operator, String reason) {
        LossOrder o = losses.selectForUpdate(id);
        if (o == null || !SUBMITTED.equals(o.getStatus()))
            throw err("只有待审核报损单可以驳回");
        if (!StringUtils.hasText(reason))
            throw err("请填写驳回原因");
        o.setStatus(REJECTED);
        o.setApprovedBy(operator);
        o.setApprovedTime(new Date());
        o.setRemark(append(o.getRemark(), "驳回：" + reason));
        losses.updateById(o);
    }

    @Transactional(rollbackFor = Exception.class)
    public void auditLoss(String id, String operator) {
        LossOrder o = losses.selectForUpdate(id);
        if (o == null)
            throw err("报损单不存在");
        if (COMPLETED.equals(o.getStatus()))
            throw err("报损单已审核，不能重复审核");
        if (!SUBMITTED.equals(o.getStatus()))
            throw err("只有待审核报损单可以审核");
        Date now = new Date();
        for (LossOrderItem i : lossDetail(id).getItems()) {
            InventoryBatch b = batches.selectByIdForUpdate(i.getBatchId());
            if (b == null || b.getAvailableQuantity().compareTo(i.getQuantity()) < 0)
                throw err("批次库存不足：" + (b == null ? i.getBatchId() : b.getBatchNo()));
            b.setAvailableQuantity(b.getAvailableQuantity().subtract(i.getQuantity()));
            batches.updateById(b);
            ledger(o.getTenantId(), i.getProductId(), b, "LOSS", o.getId(), o.getLossNo(),
                    i.getQuantity().negate(), i.getUnitCost(), now, operator, "报损：" + o.getReasonType());
        }
        o.setStatus(COMPLETED);
        o.setApprovedBy(operator);
        o.setApprovedTime(now);
        losses.updateById(o);
    }

    public IPage<Stocktake> stocktakes(Page<Stocktake> p, String status) {
        return stocktakes.selectPage(p,
                new LambdaQueryWrapper<Stocktake>()
                        .eq(StringUtils.hasText(status), Stocktake::getStatus, status)
                        .orderByDesc(Stocktake::getStocktakeDate)
                        .orderByDesc(Stocktake::getCreateTime));
    }

    public StocktakeDetail stocktakeDetail(String id) {
        Stocktake s = stocktakes.selectById(id);
        if (s == null)
            throw err("盘点单不存在");
        StockAdjustment a = adjustments.selectOne(new LambdaQueryWrapper<StockAdjustment>()
                        .eq(StockAdjustment::getSourceType, "STOCKTAKE")
                        .eq(StockAdjustment::getSourceId, id)
                        .last("limit 1"));
        return new StocktakeDetail(s,
                stocktakeItems.selectList(new LambdaQueryWrapper<StocktakeItem>()
                                .eq(StocktakeItem::getStocktakeId, id)
                                .orderByAsc(StocktakeItem::getLineNo)),
                a,
                a == null ? List.of()
                          : adjustmentItems.selectList(new LambdaQueryWrapper<StockAdjustmentItem>()
                                            .eq(StockAdjustmentItem::getAdjustmentId, a.getId())
                                            .orderByAsc(StockAdjustmentItem::getLineNo)));
    }

    @Transactional(rollbackFor = Exception.class)
    public String createStocktake(StocktakeRequest r, String operator) {
        String scope = StringUtils.hasText(r.getScopeType()) ? r.getScopeType() : "ALL";
        if (!Set.of("ALL", "CATEGORY", "PRODUCT").contains(scope))
            throw err("盘点范围不正确");
        if (!"ALL".equals(scope) && !StringUtils.hasText(r.getScopeValue()))
            throw err("请选择盘点范围");
        Stocktake s = new Stocktake();
        s.setId(IdWorker.getIdStr());
        s.setStocktakeNo(number("ST"));
        s.setStocktakeDate(LocalDate.now());
        s.setScopeType(scope);
        s.setScopeValue(r.getScopeValue());
        s.setStatus(STOCKTAKING);
        s.setCountedBy(operator);
        s.setRemark(r.getRemark());
        s.setTenantId(0);
        stocktakes.insert(s);
        LambdaQueryWrapper<InventoryBatch> q =
                new LambdaQueryWrapper<InventoryBatch>()
                        .gt(InventoryBatch::getAvailableQuantity, BigDecimal.ZERO)
                        .orderByAsc(InventoryBatch::getProductId)
                        .orderByAsc(InventoryBatch::getExpiryDate);
        if ("PRODUCT".equals(scope))
            q.eq(InventoryBatch::getProductId, r.getScopeValue());
        if ("CATEGORY".equals(scope)) {
            List<String> ids = products.selectList(new LambdaQueryWrapper<Product>().eq(
                                                           Product::getCategoryId, r.getScopeValue()))
                                       .stream()
                                       .map(Product::getId)
                                       .toList();
            if (ids.isEmpty())
                throw err("该分类没有可盘点商品");
            q.in(InventoryBatch::getProductId, ids);
        }
        List<InventoryBatch> bs = batches.selectList(q);
        if (bs.isEmpty())
            throw err("盘点范围内没有库存批次");
        int n = 1;
        for (InventoryBatch b : bs) {
            StocktakeItem i = new StocktakeItem();
            i.setId(IdWorker.getIdStr());
            i.setStocktakeId(s.getId());
            i.setLineNo(n++);
            i.setProductId(b.getProductId());
            i.setBatchId(b.getId());
            i.setBookQuantity(b.getAvailableQuantity());
            i.setUnitCost(b.getUnitCost());
            i.setTenantId(s.getTenantId());
            stocktakeItems.insert(i);
        }
        return s.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveCounts(String id, StocktakeRequest r, String operator) {
        Stocktake s = stocktakes.selectForUpdate(id);
        if (s == null || !STOCKTAKING.equals(s.getStatus()))
            throw err("只有盘点中的单据可以录入实盘数");
        Map<String, StocktakeItem> own = stocktakeDetail(id).getItems().stream().collect(
                Collectors.toMap(StocktakeItem::getId, x -> x));
        if (r.getItems() == null || r.getItems().size() != own.size())
            throw err("必须录入全部批次的实盘数");
        for (StocktakeRequest.Count c : r.getItems()) {
            StocktakeItem i = own.get(c.getItemId());
            if (i == null)
                throw err("盘点明细不属于当前盘点单");
            nonnegative(c.getActualQuantity(), "实盘数量");
            i.setActualQuantity(c.getActualQuantity());
            i.setDifferenceQuantity(c.getActualQuantity().subtract(i.getBookQuantity()));
            i.setDifferenceAmount(
                    i.getDifferenceQuantity().multiply(i.getUnitCost()).setScale(2, RoundingMode.HALF_UP));
            i.setRemark(c.getRemark());
            stocktakeItems.updateById(i);
        }
        s.setCountedBy(operator);
        stocktakes.updateById(s);
    }

    @Transactional(rollbackFor = Exception.class)
    public void submitStocktake(String id) {
        Stocktake s = stocktakes.selectForUpdate(id);
        if (s == null || !STOCKTAKING.equals(s.getStatus()))
            throw err("只有盘点中的单据可以提交");
        if (stocktakeDetail(id).getItems().stream().anyMatch(i -> i.getActualQuantity() == null))
            throw err("请先录入全部实盘数量");
        s.setStatus(SUBMITTED);
        stocktakes.updateById(s);
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelStocktake(String id) {
        Stocktake s = stocktakes.selectForUpdate(id);
        if (s == null || !(STOCKTAKING.equals(s.getStatus()) || DRAFT.equals(s.getStatus())))
            throw err("只有盘点中的单据可以作废");
        s.setStatus(CANCELLED);
        stocktakes.updateById(s);
    }

    @Transactional(rollbackFor = Exception.class)
    public void auditStocktake(String id, String operator) {
        Stocktake s = stocktakes.selectForUpdate(id);
        if (s == null)
            throw err("盘点单不存在");
        if (COMPLETED.equals(s.getStatus()))
            throw err("盘点单已审核，不能重复审核");
        if (!SUBMITTED.equals(s.getStatus()))
            throw err("只有待审核盘点单可以审核");
        List<StocktakeItem> items = stocktakeDetail(id).getItems();
        List<InventoryBatch> locked = new ArrayList<>();
        for (StocktakeItem i : items) {
            InventoryBatch b = batches.selectByIdForUpdate(i.getBatchId());
            if (b == null || b.getAvailableQuantity().compareTo(i.getBookQuantity()) != 0)
                throw err("批次库存自快照后已变化，请作废后重新盘点："
                        + (b == null ? i.getBatchId() : b.getBatchNo()));
            locked.add(b);
        }
        Date now = new Date();
        StockAdjustment a = new StockAdjustment();
        a.setId(IdWorker.getIdStr());
        a.setAdjustmentNo(number("AD"));
        a.setSourceType("STOCKTAKE");
        a.setSourceId(s.getId());
        a.setAdjustmentTime(now);
        a.setTotalQuantityChange(items.stream()
                        .map(StocktakeItem::getDifferenceQuantity)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
        a.setTotalAmountChange(items.stream()
                        .map(StocktakeItem::getDifferenceAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
        a.setStatus(COMPLETED);
        a.setCompletedBy(operator);
        a.setCompletedTime(now);
        a.setRemark("盘点单" + s.getStocktakeNo() + "审核生成");
        a.setTenantId(s.getTenantId());
        adjustments.insert(a);
        int n = 1;
        for (int x = 0; x < items.size(); x++) {
            StocktakeItem i = items.get(x);
            InventoryBatch b = locked.get(x);
            BigDecimal diff = i.getDifferenceQuantity();
            if (diff.signum() == 0)
                continue;
            b.setAvailableQuantity(i.getActualQuantity());
            if (diff.signum() > 0)
                b.setInitialQuantity(b.getInitialQuantity().add(diff));
            batches.updateById(b);
            StockAdjustmentItem ai = new StockAdjustmentItem();
            ai.setId(IdWorker.getIdStr());
            ai.setAdjustmentId(a.getId());
            ai.setLineNo(n++);
            ai.setProductId(i.getProductId());
            ai.setBatchId(b.getId());
            ai.setBatchNo(b.getBatchNo());
            ai.setQuantityChange(diff);
            ai.setUnitCost(i.getUnitCost());
            ai.setAmountChange(i.getDifferenceAmount());
            ai.setReason(diff.signum() > 0 ? "盘盈" : "盘亏");
            ai.setTenantId(s.getTenantId());
            adjustmentItems.insert(ai);
            ledger(s.getTenantId(), i.getProductId(), b, "STOCKTAKE", s.getId(), s.getStocktakeNo(), diff,
                    i.getUnitCost(), now, operator, ai.getReason() + "，调整单" + a.getAdjustmentNo());
        }
        s.setStatus(COMPLETED);
        s.setApprovedBy(operator);
        s.setApprovedTime(now);
        stocktakes.updateById(s);
    }

    private void ledger(Integer tenant,
            String product,
            InventoryBatch b,
            String type,
            String businessId,
            String businessNo,
            BigDecimal qty,
            BigDecimal cost,
            Date now,
            String operator,
            String remark) {
        InventoryLedger l = new InventoryLedger();
        l.setId(IdWorker.getIdStr());
        l.setFlowNo(number("IL"));
        l.setProductId(product);
        l.setBatchId(b.getId());
        l.setBatchNo(b.getBatchNo());
        l.setBusinessType(type);
        l.setBusinessId(businessId);
        l.setBusinessNo(businessNo);
        l.setQuantityChange(qty);
        l.setBalanceQuantity(batches.sumAvailable(tenant, product));
        l.setUnitCost(cost);
        l.setAmountChange(qty.multiply(cost).setScale(2, RoundingMode.HALF_UP));
        l.setOccurredTime(now);
        l.setOperator(operator);
        l.setRemark(remark);
        l.setTenantId(tenant);
        ledgers.insert(l);
    }

    private String number(String p) {
        return p + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + IdWorker.getIdStr().substring(10);
    }

    private BigDecimal zero(BigDecimal x) {
        return x == null ? BigDecimal.ZERO : x;
    }

    private void positive(BigDecimal x, String n) {
        if (x == null || x.signum() <= 0)
            throw err(n + "必须大于0");
    }

    private void nonnegative(BigDecimal x, String n) {
        if (x == null || x.signum() < 0)
            throw err(n + "不能小于0");
    }

    private JeecgBootException err(String s) {
        return new JeecgBootException(s);
    }

    private String append(String a, String b) {
        return StringUtils.hasText(a) ? a + "；" + b : b;
    }
}
