package org.jeecg.modules.supermarket.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.dto.PurchaseOrderDetail;
import org.jeecg.modules.supermarket.dto.PurchaseOrderRequest;
import org.jeecg.modules.supermarket.dto.StockInRequest;
import org.jeecg.modules.supermarket.entity.*;
import org.jeecg.modules.supermarket.mapper.*;
import org.jeecg.modules.supermarket.service.PurchaseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PurchaseServiceImpl
        extends ServiceImpl<PurchaseOrderMapper, PurchaseOrder> implements PurchaseService {
    private static final String DRAFT = "DRAFT", SUBMITTED = "SUBMITTED", COMPLETED = "COMPLETED",
                                CANCELLED = "CANCELLED";
    private final PurchaseOrderItemMapper itemMapper;
    private final StockInMapper stockInMapper;
    private final StockInItemMapper stockInItemMapper;
    private final InventoryBatchMapper batchMapper;
    private final InventoryLedgerMapper ledgerMapper;
    private final SupplierPayableMapper payableMapper;
    private final SupplierMapper supplierMapper;
    private final ProductMapper productMapper;

    public PurchaseServiceImpl(PurchaseOrderItemMapper itemMapper,
            StockInMapper stockInMapper,
            StockInItemMapper stockInItemMapper,
            InventoryBatchMapper batchMapper,
            InventoryLedgerMapper ledgerMapper,
            SupplierPayableMapper payableMapper,
            SupplierMapper supplierMapper,
            ProductMapper productMapper) {
        this.itemMapper = itemMapper;
        this.stockInMapper = stockInMapper;
        this.stockInItemMapper = stockInItemMapper;
        this.batchMapper = batchMapper;
        this.ledgerMapper = ledgerMapper;
        this.payableMapper = payableMapper;
        this.supplierMapper = supplierMapper;
        this.productMapper = productMapper;
    }

    @Override
    public IPage<PurchaseOrder> pageOrders(Page<PurchaseOrder> page, PurchaseOrder f) {
        LambdaQueryWrapper<PurchaseOrder> q =
                new LambdaQueryWrapper<PurchaseOrder>().orderByDesc(PurchaseOrder::getCreateTime);
        if (f != null)
            q.eq(StringUtils.hasText(f.getOrderNo()), PurchaseOrder::getOrderNo, f.getOrderNo())
                    .eq(StringUtils.hasText(f.getSupplierId()), PurchaseOrder::getSupplierId,
                            f.getSupplierId())
                    .eq(StringUtils.hasText(f.getStatus()), PurchaseOrder::getStatus, f.getStatus());
        return page(page, q);
    }

    @Override
    public PurchaseOrderDetail detail(String id) {
        PurchaseOrder order = getById(id);
        if (order == null)
            throw new JeecgBootException("采购单不存在");
        return new PurchaseOrderDetail(order, items(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String saveDraft(PurchaseOrderRequest req) {
        if (req == null || req.getOrder() == null)
            throw new JeecgBootException("采购单不能为空");
        PurchaseOrder order = req.getOrder();
        boolean editing = StringUtils.hasText(order.getId());
        if (editing) {
            PurchaseOrder current = baseMapper.selectForUpdate(order.getId());
            if (current == null)
                throw new JeecgBootException("采购单不存在");
            if (!DRAFT.equals(current.getStatus()))
                throw new JeecgBootException("只有草稿采购单可以修改");
            order.setOrderNo(current.getOrderNo());
            order.setStatus(DRAFT);
            order.setReceivedQuantity(BigDecimal.ZERO);
            order.setTenantId(current.getTenantId());
        } else {
            order.setId(IdWorker.getIdStr());
            order.setOrderNo(number("PO"));
            order.setStatus(DRAFT);
            order.setReceivedQuantity(BigDecimal.ZERO);
            if (order.getOrderDate() == null)
                order.setOrderDate(LocalDate.now());
            if (order.getTenantId() == null)
                order.setTenantId(0);
        }
        Supplier supplier = supplierMapper.selectById(order.getSupplierId());
        if (supplier == null || !Integer.valueOf(1).equals(supplier.getStatus()))
            throw new JeecgBootException("供应商不存在或已停用");
        List<PurchaseOrderItem> lines =
                validateOrderItems(req.getItems(), order.getId(), order.getTenantId());
        order.setTotalQuantity(
                lines.stream().map(PurchaseOrderItem::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add));
        order.setTotalAmount(
                lines.stream().map(PurchaseOrderItem::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
        if (editing) {
            updateById(order);
            itemMapper.deleteByPurchaseOrderIdPhysical(order.getId());
        } else
            save(order);
        lines.forEach(itemMapper::insert);
        return order.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(String id) {
        changeDraftStatus(id, SUBMITTED, "只有草稿采购单可以提交");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(String id) {
        changeDraftStatus(id, CANCELLED, "只有草稿采购单可以取消");
    }

    private void changeDraftStatus(String id, String target, String message) {
        PurchaseOrder order = baseMapper.selectForUpdate(id);
        if (order == null)
            throw new JeecgBootException("采购单不存在");
        if (!DRAFT.equals(order.getStatus()))
            throw new JeecgBootException(message);
        order.setStatus(target);
        updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StockIn receive(StockInRequest req, String operator) {
        if (req == null || !StringUtils.hasText(req.getPurchaseOrderId()))
            throw new JeecgBootException("采购单不能为空");
        PurchaseOrder order = baseMapper.selectForUpdate(req.getPurchaseOrderId());
        if (order == null)
            throw new JeecgBootException("采购单不存在");
        if (!SUBMITTED.equals(order.getStatus()))
            throw new JeecgBootException(COMPLETED.equals(order.getStatus()) ? "采购单已入库，不能重复入库"
                                                                             : "只有已提交采购单可以入库");
        if (stockInMapper.selectCount(
                    new LambdaQueryWrapper<StockIn>().eq(StockIn::getPurchaseOrderId, order.getId()))
                > 0)
            throw new JeecgBootException("采购单已登记到货，不能重复生成入库单");

        List<PurchaseOrderItem> poItems = items(order.getId());
        Map<String, PurchaseOrderItem> poMap =
                poItems.stream().collect(Collectors.toMap(PurchaseOrderItem::getId, Function.identity()));
        List<StockInItem> received = req.getItems() == null ? Collections.emptyList() : req.getItems();
        if (received.size() != poItems.size())
            throw new JeecgBootException("整单入库必须包含全部采购明细");
        Set<String> seen = new HashSet<>();
        for (StockInItem line : received) {
            PurchaseOrderItem po = poMap.get(line.getPurchaseOrderItemId());
            if (po == null || !seen.add(po.getId()))
                throw new JeecgBootException("入库明细与采购单不匹配");
            if (!Objects.equals(po.getProductId(), line.getProductId()) || line.getQuantity() == null
                    || line.getQuantity().compareTo(po.getQuantity()) != 0)
                throw new JeecgBootException("整单入库数量和商品必须与采购单一致");
            if (!StringUtils.hasText(line.getBatchNo()))
                throw new JeecgBootException("商品批次不能为空");
            if (line.getUnitCost() == null)
                line.setUnitCost(po.getUnitCost());
            positive(line.getUnitCost(), "采购成本", true);
            Product product = productMapper.selectById(line.getProductId());
            if (product == null)
                throw new JeecgBootException("入库商品不存在");
            if (product.getShelfLifeDays() != null && product.getShelfLifeDays() > 0
                    && line.getExpiryDate() == null)
                throw new JeecgBootException(product.getProductName() + "有保质期，必须填写到期日期");
            if (line.getProductionDate() != null && line.getExpiryDate() != null
                    && line.getExpiryDate().isBefore(line.getProductionDate()))
                throw new JeecgBootException("到期日期不能早于生产日期");
            line.setAmount(line.getQuantity().multiply(line.getUnitCost()).setScale(2, RoundingMode.HALF_UP));
        }

        Date now = new Date();
        StockIn stockIn = new StockIn();
        stockIn.setId(IdWorker.getIdStr());
        stockIn.setStockInNo(number("SI"));
        stockIn.setPurchaseOrderId(order.getId());
        stockIn.setSupplierId(order.getSupplierId());
        stockIn.setStockInDate(now);
        stockIn.setTotalQuantity(
                received.stream().map(StockInItem::getQuantity).reduce(BigDecimal.ZERO, BigDecimal::add));
        stockIn.setTotalAmount(
                received.stream().map(StockInItem::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
        stockIn.setPayableDueDate(req.getDueDate());
        stockIn.setStatus(SUBMITTED);
        stockIn.setRemark(req.getRemark());
        stockIn.setTenantId(order.getTenantId());
        stockInMapper.insert(stockIn);

        int lineNo = 1;
        for (StockInItem line : received) {
            line.setId(IdWorker.getIdStr());
            line.setStockInId(stockIn.getId());
            line.setLineNo(lineNo++);
            line.setTenantId(order.getTenantId());
            stockInItemMapper.insert(line);
        }
        order.setReceivedQuantity(stockIn.getTotalQuantity());
        updateById(order);
        return stockIn;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditStockIn(String stockInId, String operator) {
        StockIn stockIn = stockInMapper.selectForUpdate(stockInId);
        if (stockIn == null)
            throw new JeecgBootException("入库单不存在");
        if (COMPLETED.equals(stockIn.getStatus()))
            throw new JeecgBootException("入库单已审核，不能重复审核");
        if (!SUBMITTED.equals(stockIn.getStatus()))
            throw new JeecgBootException("只有待审核入库单可以审核");
        PurchaseOrder order = baseMapper.selectForUpdate(stockIn.getPurchaseOrderId());
        if (order == null)
            throw new JeecgBootException("来源采购单不存在");
        if (!SUBMITTED.equals(order.getStatus()))
            throw new JeecgBootException(COMPLETED.equals(order.getStatus()) ? "采购单已入库，不能重复审核"
                                                                             : "来源采购单不是已提交状态");
        List<PurchaseOrderItem> poItems = items(order.getId());
        List<StockInItem> received = stockInItems(stockIn.getId());
        if (received.size() != poItems.size())
            throw new JeecgBootException("入库明细不完整，审核失败");
        Date now = new Date();
        for (StockInItem line : received) {
            InventoryBatch batch =
                    batchMapper.selectForUpdate(order.getTenantId(), line.getProductId(), line.getBatchNo());
            if (batch == null) {
                batch = new InventoryBatch();
                batch.setId(IdWorker.getIdStr());
                batch.setProductId(line.getProductId());
                batch.setBatchNo(line.getBatchNo());
                batch.setProductionDate(line.getProductionDate());
                batch.setExpiryDate(line.getExpiryDate());
                batch.setUnitCost(line.getUnitCost());
                batch.setInitialQuantity(line.getQuantity());
                batch.setAvailableQuantity(line.getQuantity());
                batch.setLockedQuantity(BigDecimal.ZERO);
                batch.setSourceType("STOCK_IN");
                batch.setSourceId(stockIn.getId());
                batch.setTenantId(order.getTenantId());
                batchMapper.insert(batch);
            } else {
                if (batch.getUnitCost().compareTo(line.getUnitCost()) != 0
                        || !Objects.equals(batch.getExpiryDate(), line.getExpiryDate()))
                    throw new JeecgBootException("同一商品批次的成本或到期日期不一致");
                batch.setInitialQuantity(batch.getInitialQuantity().add(line.getQuantity()));
                batch.setAvailableQuantity(batch.getAvailableQuantity().add(line.getQuantity()));
                batchMapper.updateById(batch);
            }
            InventoryLedger ledger = new InventoryLedger();
            ledger.setId(IdWorker.getIdStr());
            ledger.setFlowNo(number("IL"));
            ledger.setProductId(line.getProductId());
            ledger.setBatchId(batch.getId());
            ledger.setBatchNo(batch.getBatchNo());
            ledger.setBusinessType("STOCK_IN");
            ledger.setBusinessId(stockIn.getId());
            ledger.setBusinessNo(stockIn.getStockInNo());
            ledger.setQuantityChange(line.getQuantity());
            ledger.setBalanceQuantity(batchMapper.sumAvailable(order.getTenantId(), line.getProductId()));
            ledger.setUnitCost(line.getUnitCost());
            ledger.setAmountChange(line.getAmount());
            ledger.setOccurredTime(now);
            ledger.setOperator(operator);
            ledger.setRemark("采购入库");
            ledger.setTenantId(order.getTenantId());
            ledgerMapper.insert(ledger);
        }

        SupplierPayable payable = new SupplierPayable();
        payable.setId(IdWorker.getIdStr());
        payable.setPayableNo(number("AP"));
        payable.setSupplierId(order.getSupplierId());
        payable.setStockInId(stockIn.getId());
        payable.setStockInNo(stockIn.getStockInNo());
        payable.setPayableDate(LocalDate.now());
        payable.setDueDate(stockIn.getPayableDueDate());
        payable.setPayableAmount(stockIn.getTotalAmount());
        payable.setPaidAmount(BigDecimal.ZERO);
        payable.setOutstandingAmount(stockIn.getTotalAmount());
        payable.setStatus("UNPAID");
        payable.setRemark("采购入库自动生成");
        payable.setTenantId(order.getTenantId());
        payableMapper.insert(payable);
        order.setReceivedQuantity(order.getTotalQuantity());
        order.setStatus(COMPLETED);
        updateById(order);
        poItems.forEach(i -> {
            i.setReceivedQuantity(i.getQuantity());
            itemMapper.updateById(i);
        });
        stockIn.setStatus(COMPLETED);
        stockIn.setCompletedBy(operator);
        stockIn.setCompletedTime(now);
        stockInMapper.updateById(stockIn);
    }

    private List<PurchaseOrderItem> validateOrderItems(
            List<PurchaseOrderItem> values, String orderId, Integer tenantId) {
        if (values == null || values.isEmpty())
            throw new JeecgBootException("采购单至少需要一条明细");
        Set<String> products = new HashSet<>();
        List<PurchaseOrderItem> result = new ArrayList<>();
        int lineNo = 1;
        for (PurchaseOrderItem item : values) {
            if (!StringUtils.hasText(item.getProductId()) || !products.add(item.getProductId()))
                throw new JeecgBootException("采购商品不能为空或重复");
            Product product = productMapper.selectById(item.getProductId());
            if (product == null || !Integer.valueOf(1).equals(product.getStatus()))
                throw new JeecgBootException("商品不存在或已停用");
            positive(item.getQuantity(), "采购数量", false);
            positive(item.getUnitCost(), "采购单价", true);
            item.setId(IdWorker.getIdStr());
            item.setPurchaseOrderId(orderId);
            item.setLineNo(lineNo++);
            item.setReceivedQuantity(BigDecimal.ZERO);
            item.setAmount(item.getQuantity().multiply(item.getUnitCost()).setScale(2, RoundingMode.HALF_UP));
            item.setTenantId(tenantId);
            result.add(item);
        }
        return result;
    }

    private List<PurchaseOrderItem> items(String id) {
        return itemMapper.selectList(new LambdaQueryWrapper<PurchaseOrderItem>()
                        .eq(PurchaseOrderItem::getPurchaseOrderId, id)
                        .orderByAsc(PurchaseOrderItem::getLineNo));
    }

    private List<StockInItem> stockInItems(String id) {
        return stockInItemMapper.selectList(new LambdaQueryWrapper<StockInItem>()
                        .eq(StockInItem::getStockInId, id)
                        .orderByAsc(StockInItem::getLineNo));
    }

    private void positive(BigDecimal value, String name, boolean allowZero) {
        if (value == null || (allowZero ? value.signum() < 0 : value.signum() <= 0))
            throw new JeecgBootException(name + (allowZero ? "不能为负数" : "必须大于0"));
    }

    private String number(String prefix) {
        return prefix + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + IdWorker.getIdStr().substring(10);
    }
}
