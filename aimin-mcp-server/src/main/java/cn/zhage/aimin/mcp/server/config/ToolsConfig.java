package cn.zhage.aimin.mcp.server.config;


import cn.zhage.aimin.mcp.server.tools.TableInfoTool;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/*
 *
 * @author 渣哥
 */
@Configuration
public class ToolsConfig {

    @Bean
     public ToolCallbackProvider weatherTool(TableInfoTool weatherService) {
         return MethodToolCallbackProvider.builder().toolObjects(weatherService).build();
     }


}
