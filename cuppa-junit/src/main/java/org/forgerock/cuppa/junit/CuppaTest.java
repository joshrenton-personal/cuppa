/*
 * Copyright 2015-2016 ForgeRock AS.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.forgerock.cuppa.junit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.platform.commons.annotation.Testable;

/**
 * Identifies a class as containing Cuppa tests to be run by the {@link CuppaTestEngine} on the JUnit Platform.
 *
 * <p>This is the JUnit 5 counterpart to annotating a class with {@link org.forgerock.cuppa.Test} and
 * {@code @RunWith(CuppaRunner.class)}. It is meta-annotated with {@link org.forgerock.cuppa.Test}, so a class
 * annotated with {@code @CuppaTest} is discovered by the engine without also needing {@code @Test}. It is also
 * meta-annotated with {@link Testable}, which lets IDEs such as IntelliJ IDEA render a run action (the "green
 * arrow") directly against the annotated class.</p>
 *
 * <pre>
 * &#64;CuppaTest
 * public class MyCuppaTests {
 *     {
 *         describe("something", () -&gt; {
 *             // ...
 *         });
 *     }
 * }
 * </pre>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Testable
@org.forgerock.cuppa.Test
public @interface CuppaTest {
}
