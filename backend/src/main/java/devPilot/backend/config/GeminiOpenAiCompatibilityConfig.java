package devPilot.backend.config;

import java.io.IOException;

import org.springframework.ai.openai.http.okhttp.OpenAiHttpClientBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Google Gemini's OpenAI-compatible /v1beta/openai/embeddings endpoint returns
 * items without the `index` property and omits the root `usage` object,
 * which causes the official OpenAI Java SDK to throw `'index' is not set`
 * or `'usage' is not set`.
 *
 * This OkHttp interceptor inspects /embeddings responses and injects both the `index`
 * and `usage` fields if missing, ensuring seamless compatibility with Spring AI and Google Gemini.
 */
@Configuration
public class GeminiOpenAiCompatibilityConfig {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Bean
    public OpenAiHttpClientBuilderCustomizer geminiEmbeddingCompatibilityCustomizer() {
        return builder -> builder.interceptor(new Interceptor() {
            @Override
            public Response intercept(Chain chain) throws IOException {
                Response response = chain.proceed(chain.request());
                if (!response.isSuccessful()) {
                    return response;
                }

                String requestPath = chain.request().url().encodedPath();
                if (!requestPath.contains("/embeddings")) {
                    return response;
                }

                ResponseBody body = response.body();
                if (body == null) {
                    return response;
                }

                String bodyString = body.string();
                try {
                    JsonNode root = objectMapper.readTree(bodyString);
                    if (root != null && root.isObject()) {
                        ObjectNode rootObject = (ObjectNode) root;
                        boolean modified = false;

                        // 1. Inject missing 'usage' on root
                        if (!rootObject.has("usage") || rootObject.get("usage").isNull()) {
                            ObjectNode usageNode = objectMapper.createObjectNode();
                            usageNode.put("prompt_tokens", 0L);
                            usageNode.put("total_tokens", 0L);
                            rootObject.set("usage", usageNode);
                            modified = true;
                        }

                        // 2. Inject missing 'index' in each item in 'data' array
                        if (rootObject.has("data") && rootObject.get("data").isArray()) {
                            ArrayNode dataArray = (ArrayNode) rootObject.get("data");
                            for (int i = 0; i < dataArray.size(); i++) {
                                JsonNode item = dataArray.get(i);
                                if (item.isObject() && !item.has("index")) {
                                    ((ObjectNode) item).put("index", (long) i);
                                    modified = true;
                                }
                            }
                        }

                        if (modified) {
                            String newBodyString = objectMapper.writeValueAsString(rootObject);
                            MediaType contentType = body.contentType();
                            ResponseBody newBody = ResponseBody.create(newBodyString, contentType);
                            return response.newBuilder().body(newBody).build();
                        }
                    }
                } catch (Exception ignored) {
                    // Fall back to original body if parsing fails
                }

                MediaType contentType = body.contentType();
                ResponseBody newBody = ResponseBody.create(bodyString, contentType);
                return response.newBuilder().body(newBody).build();
            }
        });
    }
}
