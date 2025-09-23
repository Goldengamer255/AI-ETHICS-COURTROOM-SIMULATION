package nz.ac.auckland.se206.prompts;

import java.io.IOException;
import java.io.InputStream;

/**
 * Utility class for prompt engineering. This class provides methods to load and fill prompt
 * templates with dynamic data.
 */
public class PromptEngineering {

  /**
   * Retrieves a prompt template, fills it with the provided data, and returns the filled prompt.
   *
   * @param filename the ID of the prompt template to load
   * @return the filled prompt
   * @throws IllegalArgumentException if there is an error loading or filling the template
   */
  public static String getPrompt(String filename) {
    try (InputStream inputStream =
        PromptEngineering.class.getResourceAsStream("/prompts/" + filename)) {
      if (inputStream == null) {
        throw new IllegalArgumentException("Prompt file not found: " + filename);
      }
      return new String(inputStream.readAllBytes());
    } catch (IOException e) {
      e.printStackTrace();
      throw new IllegalArgumentException("Error loading the prompt file: " + filename, e);
    }
  }
}
