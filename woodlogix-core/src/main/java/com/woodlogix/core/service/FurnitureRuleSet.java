package com.woodlogix.core.service;

import com.woodlogix.core.model.FurnitureConfiguration;
import com.woodlogix.core.model.FurnitureTemplate;
import com.woodlogix.core.model.FurnitureTemplateVersion;
import com.woodlogix.core.model.ResolvedFurnitureConfiguration;

public interface FurnitureRuleSet {
    ResolvedFurnitureConfiguration resolve(
            FurnitureTemplate template,
            FurnitureTemplateVersion templateVersion,
            FurnitureConfiguration configuration);
}
