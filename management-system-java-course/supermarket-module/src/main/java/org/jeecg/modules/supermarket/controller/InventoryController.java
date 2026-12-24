package org.jeecg.modules.supermarket.controller;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.util.JwtUtil;
import org.jeecg.modules.supermarket.dto.*;
import org.jeecg.modules.supermarket.service.InventoryService;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/supermarket/inventory")
public class InventoryController {
    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    @RequiresPermissions("supermarket:inventory:list")
    public Result<?> summary(@RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize,
            String keyword,
            String categoryId,
            String warningType,
            @RequestParam(defaultValue = "30") int expiryDays) {
        return Result.ok(service.summaries(
                new Page<>(pageNo, pageSize), keyword, categoryId, warningType, expiryDays));
    }

    @GetMapping("/batches")
    @RequiresPermissions("supermarket:inventory:list")
    public Result<?> batches(String productId,
            String keyword,
            String warningType,
            @RequestParam(defaultValue = "30") int expiryDays) {
        return Result.ok(service.batches(productId, keyword, warningType, Math.max(0, expiryDays)));
    }

    @GetMapping("/loss/list")
    @RequiresPermissions("supermarket:inventory:loss")
    public Result<?> losses(@RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize,
            String status) {
        return Result.ok(service.losses(new Page<>(pageNo, pageSize), status));
    }

    @GetMapping("/loss/detail")
    @RequiresPermissions("supermarket:inventory:loss")
    public Result<?> lossDetail(@RequestParam String id) {
        return Result.ok(service.lossDetail(id));
    }

    @PostMapping("/loss/draft")
    @RequiresPermissions("supermarket:inventory:loss")
    public Result<?> loss(@RequestBody LossOrderRequest r) {
        return Result.ok(service.saveLoss(r));
    }

    @PutMapping("/loss/draft")
    @RequiresPermissions("supermarket:inventory:loss")
    public Result<?> editLoss(@RequestBody LossOrderRequest r) {
        return Result.ok(service.saveLoss(r));
    }

    @PostMapping("/loss/submit")
    @RequiresPermissions("supermarket:inventory:loss")
    public Result<?> submitLoss(@RequestParam String id) {
        service.submitLoss(id);
        return Result.ok("提交成功");
    }

    @PostMapping("/loss/audit")
    @RequiresPermissions("supermarket:inventory:audit")
    public Result<?> auditLoss(@RequestParam String id, HttpServletRequest r) {
        service.auditLoss(id, JwtUtil.getUserNameByToken(r));
        return Result.ok("审核成功");
    }

    @PostMapping("/loss/reject")
    @RequiresPermissions("supermarket:inventory:audit")
    public Result<?> rejectLoss(@RequestParam String id, @RequestParam String reason, HttpServletRequest r) {
        service.rejectLoss(id, JwtUtil.getUserNameByToken(r), reason);
        return Result.ok("驳回成功");
    }

    @GetMapping("/stocktake/list")
    @RequiresPermissions("supermarket:inventory:stocktake")
    public Result<?> stocktakes(@RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize,
            String status) {
        return Result.ok(service.stocktakes(new Page<>(pageNo, pageSize), status));
    }

    @GetMapping("/stocktake/detail")
    @RequiresPermissions("supermarket:inventory:stocktake")
    public Result<?> stocktakeDetail(@RequestParam String id) {
        return Result.ok(service.stocktakeDetail(id));
    }

    @PostMapping("/stocktake")
    @RequiresPermissions("supermarket:inventory:stocktake")
    public Result<?> stocktake(@RequestBody StocktakeRequest x, HttpServletRequest r) {
        return Result.ok(service.createStocktake(x, JwtUtil.getUserNameByToken(r)));
    }

    @PutMapping("/stocktake/counts")
    @RequiresPermissions("supermarket:inventory:stocktake")
    public Result<?> counts(@RequestParam String id, @RequestBody StocktakeRequest x, HttpServletRequest r) {
        service.saveCounts(id, x, JwtUtil.getUserNameByToken(r));
        return Result.ok("保存成功");
    }

    @PostMapping("/stocktake/submit")
    @RequiresPermissions("supermarket:inventory:stocktake")
    public Result<?> submitStocktake(@RequestParam String id) {
        service.submitStocktake(id);
        return Result.ok("提交成功");
    }

    @PostMapping("/stocktake/audit")
    @RequiresPermissions("supermarket:inventory:audit")
    public Result<?> auditStocktake(@RequestParam String id, HttpServletRequest r) {
        service.auditStocktake(id, JwtUtil.getUserNameByToken(r));
        return Result.ok("审核成功");
    }

    @PostMapping("/stocktake/cancel")
    @RequiresPermissions("supermarket:inventory:stocktake")
    public Result<?> cancelStocktake(@RequestParam String id) {
        service.cancelStocktake(id);
        return Result.ok("作废成功");
    }
}
