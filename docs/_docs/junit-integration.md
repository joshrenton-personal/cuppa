---
title: JUnit
---

{::options parse_block_html="true" /}

Cuppa integrates with JUnit, which is useful when you have existing JUnit tests and a build system that can run them.
If you're using Maven, then we recommend you use Cuppa's
[Maven integration]({{ site.baseurl }}/docs/maven-integration) instead.

Either way, your project will need to depend on `org.forgerock.cuppa:cuppa-junit`
([download it here]({{ site.github_url }}/releases/latest)).

This can be easily included with the following Maven dependency:
```xml
<dependency>
    <groupId>org.forgerock.cuppa</groupId>
    <artifactId>cuppa-junit</artifactId>
    <version>{{ site.cuppa_version }}</version>
    <scope>test</scope>
</dependency>
```

### JUnit 4

Annotate your class with JUnit's `@RunWith` annotation instead of Cuppa's `@Test` annotation:

```java
@RunWith(CuppaRunner.class)
public class MyCuppaTests {
    {
        describe("something", () -> {
            // ...
        });
    }
}
```

### JUnit 5 (JUnit Platform)

Cuppa also provides a JUnit Platform test engine. It is registered automatically, so a build tool configured to use
the JUnit Platform (for example Gradle's `useJUnitPlatform()` or a recent Maven Surefire plugin) will discover and run
your Cuppa test classes.

Annotate your class with `@CuppaTest`:

```java
@CuppaTest
public class MyCuppaTests {
    {
        describe("something", () -> {
            // ...
        });
    }
}
```

`@CuppaTest` is meta-annotated with JUnit's `@Testable`, so IDEs such as IntelliJ IDEA show a run action (the "green
arrow") against the class, letting you run it directly from the editor. A class annotated with Cuppa's own
`@Test` is also discovered by the engine, but only `@CuppaTest` enables the IDE run action.

<div class="alert alert-info" role="alert">
#### Note

You cannot mix JUnit and Cuppa tests in a class.
</div>
