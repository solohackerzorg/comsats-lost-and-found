package com.comsats.lostandfound.service;

import com.comsats.lostandfound.model.Item;

import java.util.List;

/** One possible pairing between a lost report and a found report. */
public record MatchResult(Item item, int score, List<String> reasons) {

    public String reasonText() {
        return String.join(", ", reasons);
    }
}
