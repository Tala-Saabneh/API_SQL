package com.tala.miniapi.model;

import java.util.List;

public class CoursePage {

    private List<Course> items;
    private int page;
    private int size;
    private long totalItems;
    private long totalPages;

    public CoursePage(List<Course> items, int page, int size,
                      long totalItems, long totalPages) {
        this.items = items;
        this.page = page;
        this.size = size;
        this.totalItems = totalItems;
        this.totalPages = totalPages;
    }

    public List<Course> getItems() {
        return items;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotalItems() {
        return totalItems;
    }

    public long getTotalPages() {
        return totalPages;
    }
}
