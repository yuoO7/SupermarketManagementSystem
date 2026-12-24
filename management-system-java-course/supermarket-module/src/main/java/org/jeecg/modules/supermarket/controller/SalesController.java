package org.jeecg.modules.supermarket.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.apache.shiro.SecurityUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.util.JwtUtil;
import org.jeecg.modules.supermarket.dto.SaleOrderRequest;
import org.jeecg.modules.supermarket.dto.SaleReturnRequest;
import org.jeecg.modules.supermarket.entity.SaleOutOrder;
import org.jeecg.modules.supermarket.service.SalesService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/supermarket/sales")
public class SalesController {
    private final SalesService service;

    public SalesController(SalesService service) {
        this.service = service;
    }

    @GetMapping("/list")
    @RequiresPermissions("supermarket:sales:list")
    public Result<?> list(SaleOutOrder filter,
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.ok(service.pageOrders(new Page<>(pageNo, pageSize), filter));
    }

    @GetMapping("/detail")
    @RequiresPermissions("supermarket:sales:list")
    public Result<?> detail(@RequestParam String id) {
        return Result.ok(service.detail(id));
    }

    @PostMapping("/draft")
    @RequiresPermissions("supermarket:sales:add")
    public Result<?> draft(@RequestBody SaleOrderRequest request, HttpServletRequest servletRequest) {
        return Result.ok(
                service.saveDraft(request, canChangePrice(), JwtUtil.getUserNameByToken(servletRequest)));
    }

    @PutMapping("/draft")
    @RequiresPermissions("supermarket:sales:edit")
    public Result<?> edit(@RequestBody SaleOrderRequest request, HttpServletRequest servletRequest) {
        return Result.ok(
                service.saveDraft(request, canChangePrice(), JwtUtil.getUserNameByToken(servletRequest)));
    }

    @PostMapping("/submit")
    @RequiresPermissions("supermarket:sales:add")
    public Result<?> submit(@RequestParam String id) {
        service.submit(id);
        return Result.ok("提交成功");
    }

    @PostMapping("/audit")
    @RequiresPermissions("supermarket:sales:audit")
    public Result<?> audit(@RequestParam String id, HttpServletRequest request) {
        service.audit(id, JwtUtil.getUserNameByToken(request));
        return Result.ok("审核成功");
    }

    @PostMapping("/reject")
    @RequiresPermissions("supermarket:sales:audit")
    public Result<?> reject(
            @RequestParam String id, @RequestParam String reason, HttpServletRequest request) {
        service.reject(id, JwtUtil.getUserNameByToken(request), reason);
        return Result.ok("驳回成功");
    }

    @GetMapping("/return/list")
    @RequiresPermissions("supermarket:sales:list")
    public Result<?> returns(@RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize,
            String saleOutOrderId) {
        return Result.ok(service.pageReturns(new Page<>(pageNo, pageSize), saleOutOrderId));
    }

    @GetMapping("/return/detail")
    @RequiresPermissions("supermarket:sales:list")
    public Result<?> returnDetail(@RequestParam String id) {
        return Result.ok(service.returnDetail(id));
    }

    @PostMapping("/return/draft")
    @RequiresPermissions("supermarket:sales:return")
    public Result<?> returnDraft(@RequestBody SaleReturnRequest request) {
        return Result.ok(service.saveReturnDraft(request));
    }

    @PutMapping("/return/draft")
    @RequiresPermissions("supermarket:sales:return")
    public Result<?> editReturn(@RequestBody SaleReturnRequest request) {
        return Result.ok(service.saveReturnDraft(request));
    }

    @PostMapping("/return/submit")
    @RequiresPermissions("supermarket:sales:return")
    public Result<?> submitReturn(@RequestParam String id) {
        service.submitReturn(id);
        return Result.ok("提交成功");
    }

    @PostMapping("/return/audit")
    @RequiresPermissions("supermarket:sales:audit")
    public Result<?> auditReturn(@RequestParam String id, HttpServletRequest request) {
        service.auditReturn(id, JwtUtil.getUserNameByToken(request));
        return Result.ok("退回审核成功");
    }

    @PostMapping("/return/reject")
    @RequiresPermissions("supermarket:sales:audit")
    public Result<?> rejectReturn(
            @RequestParam String id, @RequestParam String reason, HttpServletRequest request) {
        service.rejectReturn(id, JwtUtil.getUserNameByToken(request), reason);
        return Result.ok("驳回成功");
    }

    private boolean canChangePrice() {
        return SecurityUtils.getSubject().isPermitted("supermarket:sales:price");
    }
}
