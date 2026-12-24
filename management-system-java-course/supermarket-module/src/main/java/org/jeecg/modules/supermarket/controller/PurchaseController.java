package org.jeecg.modules.supermarket.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.util.JwtUtil;
import org.jeecg.modules.supermarket.dto.PurchaseOrderRequest;
import org.jeecg.modules.supermarket.dto.StockInRequest;
import org.jeecg.modules.supermarket.entity.PurchaseOrder;
import org.jeecg.modules.supermarket.entity.StockIn;
import org.jeecg.modules.supermarket.entity.SupplierPayable;
import org.jeecg.modules.supermarket.mapper.StockInMapper;
import org.jeecg.modules.supermarket.mapper.SupplierPayableMapper;
import org.jeecg.modules.supermarket.service.PurchaseService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/supermarket/purchase")
public class PurchaseController {
    private final PurchaseService service;
    private final StockInMapper stockInMapper;
    private final SupplierPayableMapper payableMapper;

    public PurchaseController(
            PurchaseService service, StockInMapper stockInMapper, SupplierPayableMapper payableMapper) {
        this.service = service;
        this.stockInMapper = stockInMapper;
        this.payableMapper = payableMapper;
    }

    @GetMapping("/list")
    @RequiresPermissions("supermarket:purchase:list")
    public Result<?> list(PurchaseOrder filter,
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.ok(service.pageOrders(new Page<>(pageNo, pageSize), filter));
    }

    @GetMapping("/detail")
    @RequiresPermissions("supermarket:purchase:list")
    public Result<?> detail(@RequestParam String id) {
        return Result.ok(service.detail(id));
    }

    @PostMapping("/draft")
    @RequiresPermissions("supermarket:purchase:add")
    public Result<?> draft(@RequestBody PurchaseOrderRequest request) {
        return Result.ok(service.saveDraft(request));
    }

    @PutMapping("/draft")
    @RequiresPermissions("supermarket:purchase:edit")
    public Result<?> editDraft(@RequestBody PurchaseOrderRequest request) {
        return Result.ok(service.saveDraft(request));
    }

    @PostMapping("/submit")
    @RequiresPermissions("supermarket:purchase:submit")
    public Result<?> submit(@RequestParam String id) {
        service.submit(id);
        return Result.ok("提交成功");
    }

    @PostMapping("/cancel")
    @RequiresPermissions("supermarket:purchase:cancel")
    public Result<?> cancel(@RequestParam String id) {
        service.cancel(id);
        return Result.ok("取消成功");
    }

    @PostMapping("/receive")
    @RequiresPermissions("supermarket:purchase:stockIn")
    public Result<?> receive(@RequestBody StockInRequest request, HttpServletRequest servletRequest) {
        return Result.ok(service.receive(request, JwtUtil.getUserNameByToken(servletRequest)));
    }

    @PostMapping("/stock-in/audit")
    @RequiresPermissions("supermarket:purchase:audit")
    public Result<?> auditStockIn(@RequestParam String id, HttpServletRequest servletRequest) {
        service.auditStockIn(id, JwtUtil.getUserNameByToken(servletRequest));
        return Result.ok("入库审核成功");
    }

    @GetMapping("/stock-in/list")
    @RequiresPermissions("supermarket:purchase:list")
    public Result<?> stockIns(@RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize,
            String purchaseOrderId) {
        return Result.ok(stockInMapper.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<StockIn>()
                        .eq(purchaseOrderId != null, StockIn::getPurchaseOrderId, purchaseOrderId)
                        .orderByDesc(StockIn::getStockInDate)));
    }

    @GetMapping("/payable/list")
    @RequiresPermissions("supermarket:payable:list")
    public Result<?> payables(@RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize,
            String supplierId) {
        return Result.ok(payableMapper.selectPage(new Page<>(pageNo, pageSize),
                new LambdaQueryWrapper<SupplierPayable>()
                        .eq(supplierId != null, SupplierPayable::getSupplierId, supplierId)
                        .orderByDesc(SupplierPayable::getPayableDate)));
    }
}
