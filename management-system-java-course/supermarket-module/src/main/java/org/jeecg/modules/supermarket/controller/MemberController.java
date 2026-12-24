package org.jeecg.modules.supermarket.controller;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.util.JwtUtil;
import org.jeecg.modules.supermarket.dto.MemberAdjustmentRequest;
import org.jeecg.modules.supermarket.entity.SaleOutOrder;
import org.jeecg.modules.supermarket.entity.Member;
import org.jeecg.modules.supermarket.service.MemberService;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/supermarket/member")
public class MemberController {
    private final MemberService service;

    public MemberController(MemberService service) {
        this.service = service;
    }

    @GetMapping("/list")
    @RequiresPermissions("supermarket:member:list")
    public Result<?> list(Member v,
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "10") Integer pageSize,
            HttpServletRequest req) {
        return Result.ok(service.page(
                new Page<>(pageNo, pageSize), QueryGenerator.initQueryWrapper(v, req.getParameterMap())));
    }

    @GetMapping("/enabled")
    @RequiresPermissions("supermarket:member:list")
    public Result<?> enabled() {
        return Result.ok(
                service.lambdaQuery().eq(Member::getStatus, 1).orderByAsc(Member::getMemberName).list());
    }

    @PostMapping("/add")
    @RequiresPermissions("supermarket:member:add")
    public Result<?> add(@RequestBody Member v) {
        service.saveChecked(v);
        return Result.ok("新增成功");
    }

    @PutMapping("/edit")
    @RequiresPermissions("supermarket:member:edit")
    public Result<?> edit(@RequestBody Member v) {
        service.updateChecked(v);
        return Result.ok("编辑成功");
    }

    @DeleteMapping("/delete")
    @RequiresPermissions("supermarket:member:delete")
    public Result<?> delete(@RequestParam String id) {
        service.deleteSafely(id);
        return Result.ok("删除成功");
    }

    @GetMapping("/consumption/list")
    @RequiresPermissions("supermarket:member:list")
    public Result<?> consumption(@RequestParam String memberId,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.ok(service.consumptionRecords(new Page<SaleOutOrder>(pageNo, pageSize), memberId));
    }

    @GetMapping("/consumption/summary")
    @RequiresPermissions("supermarket:member:list")
    public Result<?> summary(@RequestParam String memberId) {
        return Result.ok(service.consumptionSummary(memberId));
    }

    @GetMapping("/flows")
    @RequiresPermissions("supermarket:member:list")
    public Result<?> flows(@RequestParam String memberId) {
        return Result.ok(service.flows(memberId));
    }

    @PostMapping("/adjust")
    @RequiresPermissions("supermarket:member:adjust")
    public Result<?> adjust(@RequestBody MemberAdjustmentRequest v, HttpServletRequest req) {
        service.adjust(v, JwtUtil.getUserNameByToken(req));
        return Result.ok("调整成功");
    }
}
