package org.jeecg.modules.supermarket.controller;

import org.jeecg.common.api.vo.Result;
import org.jeecg.config.shiro.IgnoreAuth;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 超市业务模块基础接口。
 *
 * <p>当前只用于确认独立 Maven 模块已被 Jeecg 启动应用扫描，
 * 具体业务接口将在后续任务中按领域增加。</p>
 */
@RestController
@RequestMapping("/supermarket/system")
public class SupermarketSystemController {

    @GetMapping("/status")
    @IgnoreAuth
    public Result<Map<String, String>> status() {
        Map<String, String> status = new LinkedHashMap<>();
        status.put("module", "supermarket-module");
        status.put("state", "ready");
        return Result.OK("超市业务模块已加载", status);
    }
}
