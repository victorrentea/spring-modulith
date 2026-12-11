package victor.training.modulith.shared;

import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = "victor.training.modulith.shared", importOptions = DoNotIncludeTests.class)
class ModuleApisArchTest {
  // The API of each module lives in shared/api/<module>.
  // An API may use the common shared classes (eg LineItem), but never the API of another module:
  // else modules get coupled through their contracts, even if their implementations only depend on shared.
  @ArchTest
  static final ArchRule module_apis_are_independent = slices()
      .matching("victor.training.modulith.shared.api.(*)..")
      .should().notDependOnEachOther();
}
