package com.norwegiancorgi.panoptes.agents.builtin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.norwegiancorgi.panoptes.agents.AgentTypeDefinition;
import com.norwegiancorgi.panoptes.agents.AgentTypeProvider;
import com.norwegiancorgi.panoptes.agents.AgentTypeRegistry;
import com.norwegiancorgi.panoptes.sdk.Agent;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.springframework.stereotype.Component;

import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class EmailAgent implements Agent {

    private static final long DEFAULT_TIMEOUT_MS = 10_000L;
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([^}\\s]+)\\s*}}");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public JsonNode execute(JsonNode input, AgentContext context) throws Exception {
        JsonNode params = context.getParameters();

        String host = requireNonBlank(params.path("host").asText(""), "host");
        int port = params.path("port").asInt(587);
        String from = requireNonBlank(params.path("from").asText(""), "from");
        String fromName = params.path("fromName").asText(null);

        List<String> to = mergedRecipients(params, input, "to");
        List<String> cc = mergedRecipients(params, input, "cc");
        List<String> bcc = mergedRecipients(params, input, "bcc");
        if (to.isEmpty()) {
            throw new IllegalArgumentException("at least one 'to' recipient is required");
        }

        String subjectTemplate = firstNonBlank(
                input.path("subject").asText(""),
                params.path("subject").asText(""));
        String bodyTemplate = firstNonBlank(
                input.path("body").asText(""),
                params.path("body").asText(""));
        String subject = renderTemplate(subjectTemplate, input);
        String body = renderTemplate(bodyTemplate, input);
        boolean html = params.path("html").asBoolean(false);

        Session session = buildSession(params);
        MimeMessage message = new MimeMessage(session);
        message.setFrom(address(from, fromName));
        setRecipients(message, Message.RecipientType.TO, to);
        setRecipients(message, Message.RecipientType.CC, cc);
        setRecipients(message, Message.RecipientType.BCC, bcc);
        message.setSubject(subject);
        if (html) {
            message.setContent(body, "text/html; charset=utf-8");
        } else {
            message.setText(body, "utf-8");
        }

        context.getLogger().info("Sending email to {} via {}:{}", to, host, port);
        Transport.send(message);

        ObjectNode out = JsonNodeFactory.instance.objectNode();
        out.put("sent", true);
        out.put("messageId", message.getMessageID());
        ArrayNode recips = out.putArray("recipients");
        to.forEach(recips::add);
        cc.forEach(recips::add);
        bcc.forEach(recips::add);
        return out;
    }

    static Session buildSession(JsonNode params) {
        String host = params.path("host").asText("");
        int port = params.path("port").asInt(587);
        boolean auth = params.path("auth").asBoolean(true);
        boolean startTls = params.path("startTls").asBoolean(true);
        boolean ssl = params.path("ssl").asBoolean(false);
        long connectTimeout = params.path("connectTimeoutMs").asLong(DEFAULT_TIMEOUT_MS);
        long readTimeout = params.path("readTimeoutMs").asLong(DEFAULT_TIMEOUT_MS);

        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", String.valueOf(port));
        props.put("mail.smtp.auth", String.valueOf(auth));
        props.put("mail.smtp.starttls.enable", String.valueOf(startTls));
        props.put("mail.smtp.connectiontimeout", String.valueOf(connectTimeout));
        props.put("mail.smtp.timeout", String.valueOf(readTimeout));
        props.put("mail.smtp.writetimeout", String.valueOf(readTimeout));
        if (ssl) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
            props.put("mail.smtp.socketFactory.port", String.valueOf(port));
        }

        if (auth) {
            String username = params.path("username").asText("");
            String password = params.path("password").asText("");
            return Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(username, password);
                }
            });
        }
        return Session.getInstance(props);
    }

    static String renderTemplate(String template, JsonNode input) {
        if (template == null || template.isEmpty()) {
            return "";
        }
        Matcher m = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String path = m.group(1);
            m.appendReplacement(out, Matcher.quoteReplacement(resolvePath(path, input)));
        }
        m.appendTail(out);
        return out.toString();
    }

    private static String resolvePath(String path, JsonNode input) {
        if (input == null || input.isMissingNode()) {
            return "";
        }
        if (".".equals(path) || "input".equals(path)) {
            return prettyOrText(input);
        }
        String stripped = path.startsWith("input.") ? path.substring("input.".length()) : path;
        JsonNode node = input;
        for (String segment : stripped.split("\\.")) {
            if (segment.isEmpty()) continue;
            node = node.path(segment);
        }
        if (node.isMissingNode() || node.isNull()) {
            return "";
        }
        return prettyOrText(node);
    }

    private static String prettyOrText(JsonNode node) {
        if (node.isValueNode()) {
            return node.asText();
        }
        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(node);
        } catch (Exception e) {
            return node.toString();
        }
    }

    static List<String> mergedRecipients(JsonNode params, JsonNode input, String field) {
        List<String> out = new ArrayList<>();
        addRecipients(out, params.path(field));
        addRecipients(out, input.path(field));
        return out;
    }

    private static void addRecipients(List<String> out, JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return;
        }
        if (node.isArray()) {
            node.forEach(n -> {
                String v = n.asText("").trim();
                if (!v.isBlank()) out.add(v);
            });
            return;
        }
        String text = node.asText("").trim();
        if (text.isBlank()) return;
        for (String part : text.split(",")) {
            String v = part.trim();
            if (!v.isBlank()) out.add(v);
        }
    }

    private static void setRecipients(MimeMessage message, Message.RecipientType type, List<String> addresses)
            throws jakarta.mail.MessagingException {
        if (addresses.isEmpty()) return;
        InternetAddress[] parsed = new InternetAddress[addresses.size()];
        for (int i = 0; i < addresses.size(); i++) {
            parsed[i] = new InternetAddress(addresses.get(i));
        }
        message.setRecipients(type, parsed);
    }

    private static InternetAddress address(String email, String displayName)
            throws UnsupportedEncodingException, jakarta.mail.internet.AddressException {
        if (displayName == null || displayName.isBlank()) {
            return new InternetAddress(email);
        }
        return new InternetAddress(email, displayName, "utf-8");
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("parameters." + field + " must not be blank");
        }
        return value;
    }

    private static String firstNonBlank(String... values) {
        return Arrays.stream(values)
                .filter(v -> v != null && !v.isEmpty())
                .findFirst()
                .orElse("");
    }

    @Component
    public static class TypeProvider implements AgentTypeProvider {
        @Override
        public AgentTypeDefinition definition() {
            return new AgentTypeDefinition(
                    "email", "Email (SMTP)",
                    "Sends an email via SMTP; subject and body support {{path}} placeholders that reference input fields",
                    EmailAgent.class,
                    AgentTypeRegistry.schema("""
                            {
                              "$schema": "https://json-schema.org/draft/2020-12/schema",
                              "type": "object",
                              "description": "Any event payload — referenced by {{path}} placeholders in subject/body. Optional overrides: to, cc, bcc, subject, body.",
                              "properties": {
                                "to":      { "oneOf": [{ "type": "string" }, { "type": "array", "items": { "type": "string" } }] },
                                "cc":      { "oneOf": [{ "type": "string" }, { "type": "array", "items": { "type": "string" } }] },
                                "bcc":     { "oneOf": [{ "type": "string" }, { "type": "array", "items": { "type": "string" } }] },
                                "subject": { "type": "string" },
                                "body":    { "type": "string" }
                              }
                            }"""),
                    AgentTypeRegistry.schema("""
                            {
                              "$schema": "https://json-schema.org/draft/2020-12/schema",
                              "type": "object",
                              "properties": {
                                "sent":       { "type": "boolean" },
                                "messageId":  { "type": ["string", "null"] },
                                "recipients": { "type": "array", "items": { "type": "string" } }
                              },
                              "required": ["sent", "recipients"]
                            }"""),
                    AgentTypeRegistry.schema("""
                            {
                              "host": "smtp.example.com",
                              "port": 587,
                              "username": "",
                              "password": "",
                              "auth": true,
                              "startTls": true,
                              "ssl": false,
                              "connectTimeoutMs": 10000,
                              "readTimeoutMs": 10000,
                              "from": "no-reply@example.com",
                              "fromName": "",
                              "to": [],
                              "cc": [],
                              "bcc": [],
                              "subject": "Panoptes event",
                              "body": "{{.}}",
                              "html": false
                            }""")
            );
        }
    }
}
