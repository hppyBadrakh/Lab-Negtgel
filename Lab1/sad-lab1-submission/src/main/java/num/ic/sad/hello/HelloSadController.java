package num.ic.sad.hello;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Week 1 smoke-test endpoint.
 *
 * <p>Exists to prove the toolchain end to end: JDK 21 compiles it, Spring Boot
 * serves it, JUnit 5 asserts it, and the CI pipeline reproduces all three.
 * It deliberately holds no business logic — from Week 2 the domain code lives
 * behind a service boundary, not in the controller.
 */
@RestController
public class HelloSadController {

    @GetMapping("/hello-sad")
    public String hello() {
        return "Hello, SAD!";
    }
}
