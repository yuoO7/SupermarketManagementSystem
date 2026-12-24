package org.jeecg.modules.supermarket.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.supermarket.dto.*;
import org.jeecg.modules.supermarket.service.ReportService;
import org.jeecgframework.poi.excel.def.NormalExcelConstants;
import org.jeecgframework.poi.excel.entity.ExportParams;
import org.jeecgframework.poi.excel.view.JeecgEntityExcelView;
import org.apache.shiro.SecurityUtils;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/supermarket/report")
public class ReportController {
    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    @GetMapping("/daily")
    @RequiresPermissions("supermarket:report:view")
    public Result<?> daily(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return Result.ok(service.daily(startDate, endDate));
    }

    @GetMapping("/best-selling")
    @RequiresPermissions("supermarket:report:view")
    public Result<?> best(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "QUANTITY") String sortBy,
            @RequestParam(defaultValue = "20") int limit) {
        return Result.ok(service.bestSelling(startDate, endDate, sortBy, limit));
    }

    @GetMapping("/slow-moving")
    @RequiresPermissions("supermarket:report:view")
    public Result<?> slow(@RequestParam(defaultValue = "30") int days) {
        return Result.ok(service.slowMoving(days));
    }

    @GetMapping("/gross-profit")
    @RequiresPermissions("supermarket:report:view")
    public Result<?> profit(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return Result.ok(service.grossProfit(startDate, endDate));
    }

    @GetMapping("/ledger")
    @RequiresPermissions("supermarket:report:view")
    public Result<?> ledger(@RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize,
            String productId,
            String businessType,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return Result.ok(
                service.ledger(new Page<>(pageNo, pageSize), productId, businessType, startDate, endDate));
    }

    @GetMapping("/export/{type}")
    @RequiresPermissions("supermarket:report:export")
    public ModelAndView export(@PathVariable String type,
            @RequestParam(required = false) @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "QUANTITY") String sortBy,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "30") int days,
            String productId,
            String businessType) {
        return switch (type) {
            case "daily" -> excel("日营业报表", DailySalesReport.class, service.daily(startDate, endDate));
            case "best-selling" ->
                excel("畅销商品报表", ProductSalesReport.class,
                        service.bestSelling(startDate, endDate, sortBy, limit));
            case "slow-moving" -> excel("滞销商品报表", ProductSalesReport.class, service.slowMoving(days));
            case "gross-profit" ->
                excel("毛利报表", GrossProfitReport.class, service.grossProfit(startDate, endDate));
            case "ledger" ->
                excel("库存台账", InventoryLedgerReport.class,
                        service.ledger(new Page<>(1, 100000), productId, businessType, startDate, endDate)
                                .getRecords());
            default -> throw new org.jeecg.common.exception.JeecgBootException("不支持的报表类型");
        };
    }

    private <T> ModelAndView excel(String title, Class<T> clazz, List<T> data) {
        LoginUser user = (LoginUser) SecurityUtils.getSubject().getPrincipal();
        ModelAndView mv = new ModelAndView(new JeecgEntityExcelView());
        mv.addObject(NormalExcelConstants.FILE_NAME, title);
        mv.addObject(NormalExcelConstants.CLASS, clazz);
        mv.addObject(NormalExcelConstants.PARAMS,
                new ExportParams(title, "导出人：" + (user == null ? "" : user.getRealname()), title));
        mv.addObject(NormalExcelConstants.DATA_LIST, data);
        return mv;
    }
}
