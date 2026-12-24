package org.jeecg.modules.supermarket.controller;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.supermarket.entity.Product;
import org.jeecg.modules.supermarket.service.ProductService;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/supermarket/product")
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping("/list")
    @RequiresPermissions("supermarket:product:list")
    public Result<?> list(Product v,
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest req) {
        return Result.ok(service.page(
                new Page<>(pageNo, pageSize), QueryGenerator.initQueryWrapper(v, req.getParameterMap())));
    }

    @GetMapping("/enabled")
    @RequiresPermissions("supermarket:product:list")
    public Result<?> enabled() {
        return Result.ok(
                service.lambdaQuery().eq(Product::getStatus, 1).orderByAsc(Product::getProductName).list());
    }

    @PostMapping("/add")
    @RequiresPermissions("supermarket:product:add")
    public Result<?> add(@RequestBody Product v) {
        service.saveChecked(v);
        return Result.ok("新增成功");
    }

    @PutMapping("/edit")
    @RequiresPermissions("supermarket:product:edit")
    public Result<?> edit(@RequestBody Product v) {
        service.updateChecked(v);
        return Result.ok("编辑成功");
    }

    @DeleteMapping("/delete")
    @RequiresPermissions("supermarket:product:delete")
    public Result<?> delete(@RequestParam String id) {
        service.deleteSafely(id);
        return Result.ok("删除成功");
    }
}
