package com.booklib.booklending.builder;

import org.springframework.data.domain.Page;

import com.booklib.booklending.entity.Book;
import com.booklib.booklending.model.enumeration.BookStatus;
import com.booklib.booklending.model.request.BookCreate;
import com.booklib.booklending.model.request.BookUpdate;
import com.booklib.booklending.model.response.BookDetail;
import com.booklib.booklending.model.response.PublicBook;

public class BookBuilder {

    public static BookDetail toDetail(Book book) {
        return new BookDetail(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getIsbn(),
                book.getPublicationYear(),
                book.getTotalCopies(),
                book.getAvailableCopies(),
                book.getStatus(),
                book.getCreatedAt(),
                book.getUpdatedAt()
        );
    }

    public static PublicBook toPublic(Book book) {
        return new PublicBook(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getIsbn(),
                book.getPublicationYear(),
                book.getTotalCopies(),
                book.getAvailableCopies(),
                book.getStatus(),
                book.getUpdatedAt()
        );
    }

    public static Book toEntity(BookCreate create) {
        Book book = new Book(
                create.title(),
                create.author(),
                create.isbn(),
                create.publicationYear(),
                create.totalCopies()
        );
        book.setStatus(BookStatus.AVAILABLE);
        book.setAvailableCopies(create.totalCopies());
        return book;
    }

    public static Book toEntity(BookUpdate update, Book existingBook) {
        if (update.title() != null) {
            existingBook.setTitle(update.title());
        }
        if (update.author() != null) {
            existingBook.setAuthor(update.author());
        }
        if (update.isbn() != null) {
            existingBook.setIsbn(update.isbn());
        }
        if (update.publicationYear() != null) {
            existingBook.setPublicationYear(update.publicationYear());
        }
        if (update.totalCopies() != null) {
            int difference = update.totalCopies() - existingBook.getTotalCopies();
            existingBook.setTotalCopies(update.totalCopies());
            existingBook.setAvailableCopies(existingBook.getAvailableCopies() + difference);
        }
        return existingBook;
    }

    public static Page<BookDetail> toDetailPage(Page<Book> books) {
        return books.map(BookBuilder::toDetail);
    }

    public static Page<PublicBook> toPublicPage(Page<Book> books) {
        return books.map(BookBuilder::toPublic);
    }
}
