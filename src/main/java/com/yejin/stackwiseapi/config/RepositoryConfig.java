package com.yejin.stackwiseapi.config;

import com.yejin.stackwiseapi.repository.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration // @Configurable과 헷갈리지 말기!!
public class RepositoryConfig {

    //아래 두 메서드 중 하나만 주석 해제해서 사용

    @Bean
    public PersonRepository personRepository(){
//        return new MemoryPersonRepository(); // 메모리 저장
        return new FilePersonRepository();
    }

    @Bean
    public BookRepository bookRepository(){
        return new MemoryBookRepository();
//        return new FileBookRepository(); // 파일 저장
    }
}
