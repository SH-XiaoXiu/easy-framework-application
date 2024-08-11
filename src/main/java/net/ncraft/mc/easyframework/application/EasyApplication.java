package net.ncraft.mc.easyframework.application;

import net.ncraft.mc.easyframework.LeadLoading;
import net.ncraft.mc.easyframework.application.configuration.ApplicationConfiguration;
import net.ncraft.mc.easyframework.FunctionRegister;
import net.ncraft.mc.easyframework.context.ApplicationContext;
import net.ncraft.mc.easyframework.context.core.DefaultApplicationContext;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.*;
import java.util.*;

public class EasyApplication {
    private ApplicationContext context;

    public static void run(EasyApplication application, JavaPlugin plugin) {
        ApplicationConfiguration configuration = new ApplicationConfiguration();
        run(application, plugin, configuration);
    }

    public static void run(EasyApplication application, JavaPlugin plugin, ApplicationConfiguration configuration) {

        application.context = new DefaultApplicationContext();
        application.context.addBean(application.context);
        application.context.addBean(plugin);
        //排除掉framework包
        application.context.scan(plugin.getClass(), "net.ncraft.mc.easyframework");
        //自动装配
        Set<String> loadOrder = new LinkedHashSet<>();
        InputStream boot = application.getClass().getClassLoader().getResourceAsStream("META-INF/easy.boot");
        if (boot != null) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(boot));
            //循环读每一行的Package Name
            Set<String> packageName = new LinkedHashSet<>();
            String line;
            while (true) {
                try {
                    if ((line = reader.readLine()) == null) break;
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                loadOrder.add(line);
            }
        } else {
            throw new RuntimeException("找不到META-INF/easy.boot文件");
        }

        Set<String> loadFactories = new LinkedHashSet<>();

        InputStream factories = application.getClass().getClassLoader().getResourceAsStream("META-INF/easy.factories");
        if (factories != null) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(factories));
            //循环读每一行的Package Name
            String line;
            while (true) {
                try {
                    if ((line = reader.readLine()) == null) break;
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                loadFactories.add(line);
            }
        }

        //优先按照loadOrder排序
        Set<String> scanPackage = new LinkedHashSet<>();
        scanPackage.addAll(loadOrder);
        scanPackage.addAll(loadFactories);

        for (String s : scanPackage) {
            application.context.scan(s);
        }

        application.context.init();


        for (Class<?> component : application.context.getComponents()) {
            if (LeadLoading.class.isAssignableFrom(component)) {
                LeadLoading leadLoading = (LeadLoading) application.context.getBean(component);
                leadLoading.init();
            }
        }

        application.context.initExplicitBeans();
        application.context.reAutowire();

        for (Class<?> component : application.context.getComponents()) {
            if (FunctionRegister.class.isAssignableFrom(component)) {
                FunctionRegister register = (FunctionRegister) application.context.getBean(component);
                register.register();
            }
        }

        application.context.reAutowire();
    }
}
