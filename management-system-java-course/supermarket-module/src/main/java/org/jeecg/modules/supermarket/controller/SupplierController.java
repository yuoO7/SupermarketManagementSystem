package org.jeecg.modules.supermarket.controller;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.apache.shiro.authz.annotation.Logical;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.util.JwtUtil;
import org.jeecg.modules.supermarket.dto.SupplierPaymentRequest;
import org.jeecg.modules.supermarket.entity.SupplierPayable;
import org.jeecg.modules.supermarket.entity.SupplierPayment;
import org.jeecg.modules.supermarket.entity.Supplier;
import org.jeecg.modules.supermarket.service.SupplierService;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
@RestController
@RequestMapping("/supermarket/supplier")
public class SupplierController {
    private final SupplierService service;

    public SupplierController(SupplierService service) {
        this.service = service;
    }

    @GetMapping("/list")
    @RequiresPermissions("supermarket:supplier:list")
    public Result<?> list(Supplier v,
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest req) {
        return Result.ok(service.page(
                new Page<>(pageNo, pageSize), QueryGenerator.initQueryWrapper(v, req.getParameterMap())));
    }

    @GetMapping("/enabled")
    @RequiresPermissions(
            value = {"supermarket:supplier:list", "supermarket:product:list"}, logical = Logical.OR)
    public Result<?>
    enabled() {
        return Result.ok(service.lambdaQuery()
                        .eq(Supplier::getStatus, 1)
                        .orderByAsc(Supplier::getSupplierName)
                        .list());
    }

    @PostMapping("/add")
    @RequiresPermissions("supermarket:supplier:add")
    public Result<?> add(@RequestBody Supplier v) {
        service.saveChecked(v);
        return Result.ok("新增成功");
    }

    @PutMapping("/edit")
    @RequiresPermissions("supermarket:supplier:edit")
    public Result<?> edit(@RequestBody Supplier v) {
        service.updateChecked(v);
        return Result.ok("编辑成功");
    }

    @DeleteMapping("/delete")
    @RequiresPermissions("supermarket:supplier:delete")
    public Result<?> delete(@RequestParam String id) {
        service.deleteSafely(id);
        return Result.ok("删除成功");
    }

    @GetMapping("/payable/list")
    @RequiresPermissions("supermarket:payable:list")
    public Result<?> payables(@RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize,
            String supplierId,
            String status,
            LocalDate startDate,
            LocalDate endDate) {
        return Result.ok(service.payables(
                new Page<SupplierPayable>(pageNo, pageSize), supplierId, status, startDate, endDate));
    }

    @GetMapping("/payment/list")
    @RequiresPermissions("supermarket:payable:list")
    public Result<?> payments(@RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize,
            String supplierId,
            String payableId) {
        return Result.ok(
                service.payments(new Page<SupplierPayment>(pageNo, pageSize), supplierId, payableId));
    }

    @PostMapping("/payment")
    @RequiresPermissions("supermarket:supplier:payment")
    public Result<?> pay(@RequestBody SupplierPaymentRequest v, HttpServletRequest req) {
        return Result.ok(service.registerPayment(v, JwtUtil.getUserNameByToken(req)));
    }

    @PostMapping("/payment/void")
    @RequiresPermissions("supermarket:supplier:payment:void")
    public Result<?> voidPayment(
            @RequestParam String id, @RequestParam String reason, HttpServletRequest req) {
        service.voidPayment(id, reason, JwtUtil.getUserNameByToken(req));
        return Result.ok("付款已作废");
    }
}
