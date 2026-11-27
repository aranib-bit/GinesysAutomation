package com.gsl.execution.config;

import com.gsl.enums.ApiPlatform;
import com.gsl.enums.AppFeature;
import com.gsl.enums.AppOperation;
import com.gsl.enums.ExecutionSpeed;
import com.gsl.enums.ListCheck;
import com.gsl.enums.TestScope;
import com.gsl.enums.TestType;

import java.util.Set;
import java.util.function.UnaryOperator;

/**
 * Builds a {@link TestExecutionConfig} from the {@code fw.*} properties:
 * {@code fw.operation}, {@code fw.feature}, {@code fw.scope}, {@code fw.listCheck}, {@code fw.type},
 * {@code fw.apiPlatform} (comma lists, or ALL), {@code fw.module}, {@code fw.subModule}, {@code fw.group},
 * {@code fw.unannotated=include}, {@code fw.selection.dryRun=true}, and {@code exec.speed=FAST|SLOW}.
 * The property source is injectable so the parsing is unit-testable.
 */
public final class TestExecutionConfigFactory {

    private TestExecutionConfigFactory() {}

    public static TestExecutionConfig fromSystemProperties() {
        return from(System::getProperty);
    }

    public static TestExecutionConfig from(UnaryOperator<String> props) {
        String unannotated = props.apply("fw.unannotated");
        if (unannotated != null && !unannotated.isBlank()
                && !unannotated.trim().equalsIgnoreCase("include") && !unannotated.trim().equalsIgnoreCase("exclude")) {
            throw new IllegalArgumentException("Invalid value '" + unannotated + "' for -Dfw.unannotated. Allowed: include, exclude");
        }
        return new TestExecutionConfig(
                TestExecutionValidator.parseEnumList(AppOperation.class, "fw.operation", props.apply("fw.operation"), Set.of(AppOperation.NONE)),
                TestExecutionValidator.parseEnumList(AppFeature.class, "fw.feature", props.apply("fw.feature"), Set.of()),
                TestExecutionValidator.parseEnumList(TestScope.class, "fw.scope", props.apply("fw.scope"), Set.of()),
                TestExecutionValidator.parseEnumList(ListCheck.class, "fw.listCheck", props.apply("fw.listCheck"), Set.of()),
                TestExecutionValidator.parseText(props.apply("fw.module")),
                TestExecutionValidator.parseText(props.apply("fw.subModule")),
                TestExecutionValidator.parseText(props.apply("fw.group")),
                unannotated != null && unannotated.trim().equalsIgnoreCase("include"),
                TestExecutionValidator.parseFlag("fw.selection.dryRun", props.apply("fw.selection.dryRun")),
                TestExecutionValidator.parseEnumList(TestType.class, "fw.type", props.apply("fw.type"), Set.of()),
                TestExecutionValidator.parseEnumList(ApiPlatform.class, "fw.apiPlatform", props.apply("fw.apiPlatform"), Set.of(ApiPlatform.K6BULK)),
                ExecutionSpeed.parse(props.apply(ExecutionSpeed.PROPERTY)));
    }
}
