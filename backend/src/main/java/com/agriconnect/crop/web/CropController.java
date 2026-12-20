package com.agriconnect.crop.web;

import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.crop.web.CropDtos.CropView;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CropController {

    private final CropRepository crops;

    public CropController(CropRepository crops) {
        this.crops = crops;
    }

    @GetMapping("/api/crops")
    public List<CropView> activeCrops() {
        return crops.findAllActive().stream().map(CropView::from).toList();
    }
}
