package com.battleforge.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode;

/**
 * Pages serialize as {content, page: {size, number, totalElements, totalPages}}: a stable
 * contract for the web client, unlike PageImpl's internal fields.
 */
@Configuration
@EnableSpringDataWebSupport(pageSerializationMode = PageSerializationMode.VIA_DTO)
public class PaginationConfig {
}
