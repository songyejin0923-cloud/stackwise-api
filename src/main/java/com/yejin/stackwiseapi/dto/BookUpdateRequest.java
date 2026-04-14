package com.yejin.stackwiseapi.dto;

import com.yejin.stackwiseapi.data.Book;
import com.yejin.stackwiseapi.data.Gender;
import com.yejin.stackwiseapi.data.Person;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

@AllArgsConstructor
@Getter
@ToString
public class BookUpdateRequest {

    @NotBlank(message = "제목은 필수 입력 항목입니다.")
    private String title;

    @NotBlank(message = "저자는 필수 입력 항목입니다.")
    private String author;

    @NotBlank(message = "가격은 음수일 수 없습니다.")
    private Integer price;

    @NotNull(message = "ISBN은 필수 입력 항목입니다.")
    private String isbn;

    public Book toBook(){
        return new Book(title, author, price, isbn);
    }

}
