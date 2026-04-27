package com.library.personcounter;

import com.library.personcounter.entity.AdminUser;
import com.library.personcounter.repository.AdminUserRepository;
import com.library.personcounter.util.PasswordUtil;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * 图书馆人数统计系统 - Spring Boot 后端入口
 */
@SpringBootApplication
public class PersonCounterApplication {

    public static void main(String[] args) {
        SpringApplication.run(PersonCounterApplication.class, args);
        System.out.println("============================================");
        System.out.println("  图书馆人数统计系统 - 后端启动成功");
        System.out.println("  访问地址: http://localhost:8080");
        System.out.println("  H2控制台: http://localhost:8080/h2-console");
        System.out.println("============================================");
    }

    /**
     * 初始化默认管理员账号（admin / admin123）
     */
    @Bean
    public CommandLineRunner initAdminUser(AdminUserRepository repo) {
        return args -> {
            if (repo.findByUsername("admin").isEmpty()) {
                AdminUser admin = new AdminUser();
                admin.setUsername("admin");
                admin.setPassword(PasswordUtil.hash("admin123"));
                repo.save(admin);
                System.out.println("[初始化] 默认管理员账号已创建: admin / admin123");
            }
        };
    }
}
