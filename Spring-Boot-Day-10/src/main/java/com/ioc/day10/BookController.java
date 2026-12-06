package com.ioc.day10;
import jakarta.validation.Valid; import org.springframework.http.HttpStatus; import org.springframework.web.bind.annotation.*; import java.util.List;
@RestController @RequestMapping("/api/books")
public class BookController {
 private final BookRepository repo; public BookController(BookRepository repo){this.repo=repo;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public Book create(@Valid @RequestBody BookRequest r){return repo.save(new Book(r.title(),r.author(),r.isbn()));}
 @GetMapping public List<Book> all(){return repo.findAll();}
 @GetMapping("/{id}") public Book get(@PathVariable Long id){return repo.findById(id).orElseThrow(()->new IllegalArgumentException("Book not found: "+id));}
 @PutMapping("/{id}") public Book update(@PathVariable Long id,@Valid @RequestBody BookRequest r){Book b=get(id);b.update(r.title(),r.author(),r.isbn());return repo.save(b);}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id){if(!repo.existsById(id))throw new IllegalArgumentException("Book not found: "+id);repo.deleteById(id);}
}
