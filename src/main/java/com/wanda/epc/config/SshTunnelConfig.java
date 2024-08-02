package com.wanda.epc.config;


import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


/**
 * @version 1.0
 * @description ssh配置 映射通道
 * @date 2023/7/29
 */
@Slf4j
@Configuration
public class SshTunnelConfig {

    @Value("${ssh.host}")
    private String sshHost;
    @Value("${ssh.port}")
    private int sshPort;
    @Value("${ssh.user}")
    private String sshUser;
    @Value("${ssh.password}")
    private String sshPassword;
    @Value("${ssh.mysqlServerPort}")
    private int serverPort;
    @Value("${mysql.host}")
    private String mysqlHost;
    @Value("${mysql.port}")
    private int mysqlPort;

    private Session session;

    @Bean
    public void createSshTunnel() {
        try {
            JSch jsch = new JSch();
            session = jsch.getSession(sshUser, sshHost, sshPort);
            session.setPassword(sshPassword);

            java.util.Properties config = new java.util.Properties();
            config.put("StrictHostKeyChecking", "no");
            config.put("PreferredAuthentications", "password");

            session.setConfig(config);
            session.connect(10000);
            int localPort = session.setPortForwardingL(mysqlPort, mysqlHost, serverPort);
            log.info("连接成功，映射端口：" + localPort);
        } catch (Exception e) {
            log.error("连接出现异常", e);
            if (session.isConnected()) {
                session.disconnect();
            }
        }
    }
}
