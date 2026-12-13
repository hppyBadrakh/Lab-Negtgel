package num.ic.sad.hello;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HelloSadControllerTest {

    @Autowired
    TestRestTemplate rest;

    @Test
    void responds() {
        assertThat(rest.getForEntity("/hello-sad", String.class).getBody())
                .isEqualTo("Hello, SAD!");
    }
}
