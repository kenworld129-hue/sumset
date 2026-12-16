package sumset.web.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import sumset.web.interceptor.CsrfInterceptor;
import sumset.web.interceptor.LoginInterceptor;

// ログイン画面とエラー画面はインターセプタを通さない。
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        /*
         * インターセプタは登録した順に呼ばれる。
         * まずログインしているかを検査し、次にCSRFトークンを検査する。
         */
        registry
            .addInterceptor(new LoginInterceptor())
            .addPathPatterns("/**")
            .excludePathPatterns("/login", "/error", "/css/**");

        registry
            .addInterceptor(new CsrfInterceptor())
            .addPathPatterns("/**")
            // ログインのPOSTは、まだCSRFトークンがないので検査しない
            .excludePathPatterns("/login", "/error");
    }
}
