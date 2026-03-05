package com.beniamin.finvista.category;

import com.beniamin.finvista.category.dto.CategoryResponse;
import com.beniamin.finvista.category.dto.CreateCategoryRequest;
import com.beniamin.finvista.category.dto.UpdateCategoryRequest;
import java.util.Locale;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CategoryMapper {
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "user", ignore = true)
	@Mapping(target = "defaultCategory", ignore = true)
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	Category toEntity(CreateCategoryRequest request);

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "user", ignore = true)
	@Mapping(target = "defaultCategory", ignore = true)
	@Mapping(target = "createdAt", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	void update(@MappingTarget Category target, UpdateCategoryRequest request);

	@Mapping(target = "isDefault", source = "defaultCategory")
	CategoryResponse toResponse(Category category);

	@AfterMapping
	default void normalize(@MappingTarget Category target) {
		if (target.getName() != null) {
			target.setName(target.getName().trim());
		}
		if (target.getIcon() != null) {
			target.setIcon(target.getIcon().trim().toLowerCase(Locale.ROOT));
		}
		if (target.getColor() != null) {
			String color = target.getColor().trim();
			if (!color.startsWith("#")) {
				color = "#" + color;
			}
			target.setColor(color.toUpperCase(Locale.ROOT));
		}
	}
}
