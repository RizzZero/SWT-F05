package com.example.screenlog.service;

import com.example.screenlog.domain.model.MediaTitle;
import com.example.screenlog.repository.MediaTitleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/** Provides a short list of featured titles for the catalog. */
@Service
public class FeaturedTitlesService {
    @Autowired
    private MediaTitleRepository mediaTitleRepository;

    public List<MediaTitle> getFeaturedTitles() {
        return mediaTitleRepository.findAll().stream().limit(3).toList();
    }
}
