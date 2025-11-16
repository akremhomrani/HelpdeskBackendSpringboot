package tn.helpdesk_platform.dto;


import lombok.Getter;
import lombok.Setter;
import tn.helpdesk_platform.model.Category;
@Getter
 @Setter
public class CategoryDto {
    private Long id;
    private String name;
    private String description;

    public CategoryDto(Category category) {
        this.id = category.getId();
        this.name = category.getName();
        this.description = category.getDescription();
    }


}