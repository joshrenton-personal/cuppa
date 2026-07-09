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

package org.forgerock.cuppa.model;

/**
 * Records the line number in the test class at which a test or test block was defined.
 *
 * <p>This is populated on a best-effort basis when tests are defined, by inspecting the stack for the frame
 * belonging to the test class. It allows reporters, such as the JUnit integration, to point tools at the exact
 * {@code describe}/{@code when}/{@code it} that a node corresponds to, rather than only the enclosing class.</p>
 */
public final class SourceLocationOption extends Option<Integer> {

    /**
     * Create a new option.
     *
     * @param lineNumber The line number in the test class at which the test or test block was defined.
     */
    public SourceLocationOption(Integer lineNumber) {
        super(lineNumber);
    }
}
