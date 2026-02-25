package com.booklib.booklending.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import com.booklib.booklending.entity.Book;
import com.booklib.booklending.repository.BookRepository;
import com.booklib.booklending.utils.HttpClientTestUtil;
import com.booklib.booklending.utils.IntegrationTest;

@IntegrationTest
class PublicBookControllerTest {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private BookRepository bookRepository;

    @BeforeEach
    void setUp() {
        bookRepository.deleteAll();

        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void shouldReturnPublicBooks_WhenListPublicBooks() throws Exception {
        // Given
        Book book = new Book("The Great Gatsby", "F. Scott Fitzgerald", "9780743273565", 1925, 5);
        bookRepository.save(book);

        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books")
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].title").value("The Great Gatsby"));
    }

    @Test
    void shouldReturnPublicBooks_WhenSearchPublicBooks() throws Exception {
        // Given
        Book book1 = new Book("The Great Gatsby", "F. Scott Fitzgerald", "9780743273565", 1925, 5);
        Book book2 = new Book("1984", "George Orwell", "9780451524935", 1949, 3);
        bookRepository.save(book1);
        bookRepository.save(book2);

        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books")
                .param("query", "Gatsby")
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("The Great Gatsby"));
    }

    @Test
    void shouldReturnPublicBook_WhenGetPublicBook() throws Exception {
        // Given
        Book book = bookRepository.save(new Book("Title", "Author", "isbn", 2020, 1));

        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books/{id}", book.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Title"));
    }

    @Test
    void shouldReturnNotFound_WhenGetPublicBookNotFound() throws Exception {
        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books/{id}", 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnPaginatedBooks_WhenPageAndSizeSpecified() throws Exception {
        // Given - Create multiple books
        for (int i = 1; i <= 15; i++) {
            Book book = new Book("Book " + i, "Author " + i, "ISBN" + String.format("%013d", i), 2000 + i, 1);
            bookRepository.save(book);
        }

        // When & Then - Test pagination with page 0, size 5
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books")
                .param("page", "0")
                .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.totalElements").value(15))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.number").value(0));
    }

    @Test
    void shouldReturnEmptyPage_WhenPageExceedsAvailableData() throws Exception {
        // Given - Create only 3 books
        for (int i = 1; i <= 3; i++) {
            Book book = new Book("Book " + i, "Author " + i, "ISBN" + String.format("%013d", i), 2000 + i, 1);
            bookRepository.save(book);
        }

        // When & Then - Request page 5 (beyond available data)
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books")
                .param("page", "5")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void shouldSortBooksByTitleDescending_WhenSortDirDesc() throws Exception {
        // Given
        Book book1 = new Book("Z Book", "Author Z", "ISBN0000000001", 2020, 1);
        Book book2 = new Book("A Book", "Author A", "ISBN0000000002", 2020, 1);
        Book book3 = new Book("M Book", "Author M", "ISBN0000000003", 2020, 1);
        bookRepository.save(book1);
        bookRepository.save(book2);
        bookRepository.save(book3);

        // When & Then - Sort by title descending
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books")
                .param("page", "0")
                .param("size", "10")
                .param("sortBy", "title")
                .param("sortDir", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Z Book"))
                .andExpect(jsonPath("$.content[1].title").value("M Book"))
                .andExpect(jsonPath("$.content[2].title").value("A Book"));
    }

    @Test
    void shouldSortBooksByPublicationYearAscending_WhenSortByPublicationYear() throws Exception {
        // Given
        Book book1 = new Book("Book 2020", "Author", "ISBN0000000001", 2020, 1);
        Book book2 = new Book("Book 2018", "Author", "ISBN0000000002", 2018, 1);
        Book book3 = new Book("Book 2022", "Author", "ISBN0000000003", 2022, 1);
        bookRepository.save(book1);
        bookRepository.save(book2);
        bookRepository.save(book3);

        // When & Then - Sort by publication year ascending
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books")
                .param("page", "0")
                .param("size", "10")
                .param("sortBy", "publicationYear")
                .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].publicationYear").value(2018))
                .andExpect(jsonPath("$.content[1].publicationYear").value(2020))
                .andExpect(jsonPath("$.content[2].publicationYear").value(2022));
    }

    @Test
    void shouldReturnAllBooks_WhenNoQueryProvided() throws Exception {
        // Given
        Book book1 = new Book("The Great Gatsby", "F. Scott Fitzgerald", "9780743273565", 1925, 5);
        Book book2 = new Book("1984", "George Orwell", "9780451524935", 1949, 3);
        bookRepository.save(book1);
        bookRepository.save(book2);

        // When & Then
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    @Test
    void shouldReturnCaseInsensitiveSearchResults_WhenSearchQueryProvided() throws Exception {
        // Given
        Book book1 = new Book("The Great Gatsby", "F. Scott Fitzgerald", "9780743273565", 1925, 5);
        Book book2 = new Book("1984", "George Orwell", "9780451524935", 1949, 3);
        Book book3 = new Book("To Kill a Mockingbird", "Harper Lee", "9780061120084", 1960, 2);
        bookRepository.save(book1);
        bookRepository.save(book2);
        bookRepository.save(book3);

        // When & Then - Search for "the" (should match "The Great Gatsby")
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books")
                .param("query", "the")
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("The Great Gatsby"));
    }

    @Test
    void shouldReturnEmptySearchResults_WhenNoBooksMatchQuery() throws Exception {
        // Given
        Book book1 = new Book("The Great Gatsby", "F. Scott Fitzgerald", "9780743273565", 1925, 5);
        Book book2 = new Book("1984", "George Orwell", "9780451524935", 1949, 3);
        bookRepository.save(book1);
        bookRepository.save(book2);

        // When & Then - Search for non-existent term
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books")
                .param("query", "nonexistent")
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void shouldHandleInvalidPaginationParameters_WhenInvalidValuesProvided() throws Exception {
        // Given
        Book book = new Book("Test Book", "Test Author", "9781234567890", 2020, 1);
        bookRepository.save(book);

        // When & Then - Test with invalid page parameter (should default to 0)
        mockMvc.perform(HttpClientTestUtil.getWithApiKey("/api/v1/public/books")
                .param("page", "-1")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }
}
