package com.nhom3.quanlydonhang.cauhinh;

import java.util.HashSet;
import java.util.Set;

import javax.sql.DataSource;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class CauHinhDuLieu {
    @Bean(destroyMethod = "close")
    @Primary
    DataSource donHangDataSource(@Value("${don-hang.tep-du-lieu:orders.db}") String tep) {
        HikariDataSource dataSource = taoSqlite(tep, "schema-donhang.sql");
        nangCapBangDonHang(dataSource);
        return dataSource;
    }

    @Bean(destroyMethod = "close")
    DataSource khoDataSource(@Value("${kho.tep-du-lieu:inventory.db}") String tep) {
        HikariDataSource dataSource = taoSqlite(tep, "schema-kho.sql");
        nangCapBangSanPham(dataSource);
        return dataSource;
    }

    private static void nangCapBangDonHang(DataSource dataSource) {
        var jdbc = new JdbcTemplate(dataSource);
        Set<String> cot = new HashSet<>(jdbc.query("PRAGMA table_info(don_hang)",
                (dong, so) -> dong.getString("name")));
        if (!cot.contains("ma_nguoi_tao")) {
            jdbc.execute("ALTER TABLE don_hang ADD COLUMN ma_nguoi_tao INTEGER");
        }
        if (!cot.contains("ten_nguoi_tao")) {
            jdbc.execute("ALTER TABLE don_hang ADD COLUMN ten_nguoi_tao TEXT");
        }
    }

    private static void nangCapBangSanPham(DataSource dataSource) {
        var jdbc = new JdbcTemplate(dataSource);
        Set<String> cot = new HashSet<>(jdbc.query("PRAGMA table_info(san_pham)",
                (dong, so) -> dong.getString("name")));
        if (!cot.contains("anh_url")) {
            jdbc.execute("ALTER TABLE san_pham ADD COLUMN anh_url TEXT");
        }
    }

    @Bean
    @Primary
    JdbcTemplate donHangJdbc(@Qualifier("donHangDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    JdbcTemplate khoJdbc(@Qualifier("khoDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    @Primary
    PlatformTransactionManager donHangTx(@Qualifier("donHangDataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean
    PlatformTransactionManager khoTx(@Qualifier("khoDataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    private static HikariDataSource taoSqlite(String tep, String schema) {
        var dataSource = new HikariDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        String noiGhep = tep.contains("?") ? "&" : "?";
        dataSource.setJdbcUrl("jdbc:sqlite:" + tep + noiGhep + "foreign_keys=on&busy_timeout=5000");
        dataSource.setMaximumPoolSize(1);
        dataSource.setPoolName(schema.replace('.', '-'));
        new ResourceDatabasePopulator(true, false, null, new ClassPathResource(schema))
                .execute(dataSource);
        return dataSource;
    }
}
