package org.jeecg.modules.supermarket.controller;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.apache.shiro.authz.annotation.Logical;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.supermarket.entity.ProductCategory;
import org.jeecg.modules.supermarket.service.ProductCategoryService;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/supermarket/category")
public class ProductCategoryController {
    private final ProductCategoryService service;

    public ProductCategoryController(ProductCategoryService service) {
        this.service = service;
    }

    @GetMapping("/list")
    @RequiresPermissions("supermarket:category:list")
    public Result<?> list(ProductCategory value,
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest req) {
        QueryWrapper<ProductCategory> q = QueryGenerator.initQueryWrapper(value, req.getParameterMap());
        q.orderByAsc("sort_no");
        return Result.ok(service.page(new Page<>(pageNo, pageSize), q));
    }

    @GetMapping("/all")
    @RequiresPermissions(
            value = {"supermarket:category:list", "supermarket:product:list"}, logical = Logical.OR)
    public Result<?>
    all() {
        return Result.ok(service.lambdaQuery()
                        .eq(ProductCategory::getStatus, 1)
                        .orderByAsc(ProductCategory::getSortNo)
                        .list());
    }

    @PostMapping("/add")
    @RequiresPermissions("supermarket:category:add")
    public Result<?> add(@RequestBody ProductCategory v) {
        service.saveChecked(v);
        return Result.ok("新增成功");
    }

    @PutMapping("/edit")
    @RequiresPermissions("supermarket:category:edit")
    public Result<?> edit(@RequestBody ProductCategory v) {
        service.updateChecked(v);
        return Result.ok("编辑成功");
    }

    @DeleteMapping("/delete")
    @RequiresPermissions("supermarket:category:delete")
    public Result<?> delete(@RequestParam String id) {
        service.deleteSafely(id);
        return Result.ok("删除成功");
    }
}
