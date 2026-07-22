package com.norwegiancorgi.panoptes.agents.builtin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.norwegiancorgi.panoptes.sdk.AgentContext;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailAgentTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP);

    @Test
    void renderTemplate_substitutesTopLevelField() throws Exception {
        JsonNode input = mapper.readTree("{\"user\":\"alice\"}");

        String rendered = EmailAgent.renderTemplate("Hello {{user}}!", input);

        assertThat(rendered).isEqualTo("Hello alice!");
    }

    @Test
    void renderTemplate_substitutesNestedFieldWithDotPath() throws Exception {
        JsonNode input = mapper.readTree("{\"event\":{\"level\":\"error\",\"code\":42}}");

        String rendered = EmailAgent.renderTemplate("[{{event.level}}] code={{event.code}}", input);

        assertThat(rendered).isEqualTo("[error] code=42");
    }

    @Test
    void renderTemplate_acceptsInputPrefix() throws Exception {
        JsonNode input = mapper.readTree("{\"user\":\"bob\"}");

        String rendered = EmailAgent.renderTemplate("Hi {{input.user}}", input);

        assertThat(rendered).isEqualTo("Hi bob");
    }

    @Test
    void renderTemplate_emitsEmptyString_forMissingField() throws Exception {
        JsonNode input = mapper.readTree("{}");

        String rendered = EmailAgent.renderTemplate("value=[{{missing}}]", input);

        assertThat(rendered).isEqualTo("value=[]");
    }

    @Test
    void renderTemplate_dotAliasEmitsEntireInputAsJson() throws Exception {
        JsonNode input = mapper.readTree("{\"a\":1}");

        String rendered = EmailAgent.renderTemplate("Payload:\n{{.}}", input);

        assertThat(rendered).contains("Payload:")
                .contains("\"a\"")
                .contains("1");
    }

    @Test
    void renderTemplate_returnsEmpty_forEmptyTemplate() throws Exception {
        assertThat(EmailAgent.renderTemplate("", mapper.createObjectNode())).isEmpty();
    }

    @Test
    void renderTemplate_leavesLiteralsUntouched() throws Exception {
        JsonNode input = mapper.readTree("{\"x\":\"y\"}");

        String rendered = EmailAgent.renderTemplate("no placeholders here", input);

        assertThat(rendered).isEqualTo("no placeholders here");
    }

    @Test
    void mergedRecipients_readsArrayFromParams() throws Exception {
        List<String> recipients = EmailAgent.mergedRecipients(
                mapper.readTree("{\"to\":[\"a@x.com\",\"b@x.com\"]}"),
                mapper.readTree("{}"),
                "to");

        assertThat(recipients).containsExactly("a@x.com", "b@x.com");
    }

    @Test
    void mergedRecipients_splitsCommaSeparatedString() throws Exception {
        List<String> recipients = EmailAgent.mergedRecipients(
                mapper.readTree("{\"to\":\"a@x.com, b@x.com ,c@x.com\"}"),
                mapper.readTree("{}"),
                "to");

        assertThat(recipients).containsExactly("a@x.com", "b@x.com", "c@x.com");
    }

    @Test
    void mergedRecipients_appendsInputRecipientsToParamRecipients() throws Exception {
        List<String> recipients = EmailAgent.mergedRecipients(
                mapper.readTree("{\"to\":[\"static@x.com\"]}"),
                mapper.readTree("{\"to\":[\"dynamic@y.com\"]}"),
                "to");

        assertThat(recipients).containsExactly("static@x.com", "dynamic@y.com");
    }

    @Test
    void mergedRecipients_returnsEmpty_whenFieldMissing() throws Exception {
        List<String> recipients = EmailAgent.mergedRecipients(
                mapper.readTree("{}"), mapper.readTree("{}"), "to");

        assertThat(recipients).isEmpty();
    }

    @Test
    void execute_sendsEmailToRecipient_withRenderedSubjectAndBody() throws Exception {
        JsonNode input = mapper.readTree("{\"user\":\"alice\",\"code\":42}");

        JsonNode output = new EmailAgent().execute(input, context(paramsForGreenMail("""
                {
                  "to": ["ops@example.com"],
                  "subject": "Alert for {{user}}",
                  "body": "code={{code}}"
                }""")));

        assertThat(output.path("sent").asBoolean()).isTrue();
        assertThat(output.path("recipients")).hasSize(1);

        MimeMessage[] received = greenMail.getReceivedMessages();
        assertThat(received).hasSize(1);
        assertThat(received[0].getSubject()).isEqualTo("Alert for alice");
        assertThat(GreenMailUtil.getBody(received[0])).contains("code=42");
        assertThat(received[0].getAllRecipients()[0].toString()).isEqualTo("ops@example.com");
    }

    @Test
    void execute_sendsToAllRecipientTypes_reportingEachInOutput() throws Exception {
        JsonNode output = new EmailAgent().execute(mapper.createObjectNode(),
                context(paramsForGreenMail("""
                        {
                          "to":  ["to@example.com"],
                          "cc":  ["cc@example.com"],
                          "bcc": ["bcc@example.com"],
                          "subject": "hi",
                          "body": "hello"
                        }""")));

        assertThat(output.path("recipients")).hasSize(3);
        MimeMessage[] received = greenMail.getReceivedMessages();
        // GreenMail delivers one MimeMessage per recipient (including BCC)
        assertThat(received).hasSize(3);
    }

    @Test
    void execute_appliesInputOverrideFor_subjectAndTo() throws Exception {
        JsonNode input = mapper.readTree("""
                {"to":["dynamic@example.com"],"subject":"dynamic subject"}""");

        new EmailAgent().execute(input, context(paramsForGreenMail("""
                {
                  "to": ["static@example.com"],
                  "subject": "static subject",
                  "body": "body"
                }""")));

        MimeMessage[] received = greenMail.getReceivedMessages();
        // Both recipients receive since input.to is appended to params.to
        assertThat(received).hasSize(2);
        // Input subject wins over parameter default
        assertThat(received[0].getSubject()).isEqualTo("dynamic subject");
    }

    @Test
    void execute_sendsHtmlBody_whenHtmlFlagIsTrue() throws Exception {
        new EmailAgent().execute(mapper.createObjectNode(), context(paramsForGreenMail("""
                {
                  "to": ["a@example.com"],
                  "subject": "html",
                  "body": "<b>hi</b>",
                  "html": true
                }""")));

        MimeMessage[] received = greenMail.getReceivedMessages();
        assertThat(received[0].getContentType()).contains("text/html");
        assertThat(GreenMailUtil.getBody(received[0])).contains("<b>hi</b>");
    }

    @Test
    void execute_throws_whenHostIsMissing() {
        assertThatThrownBy(() -> new EmailAgent().execute(mapper.createObjectNode(),
                context("""
                        {
                          "from": "a@x.com",
                          "to": ["b@x.com"]
                        }""")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("host");
    }

    @Test
    void execute_throws_whenFromIsMissing() {
        assertThatThrownBy(() -> new EmailAgent().execute(mapper.createObjectNode(),
                context(paramsForGreenMail("""
                        {
                          "from": "",
                          "to": ["b@x.com"]
                        }"""))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("from");
    }

    @Test
    void execute_throws_whenNoRecipients() {
        assertThatThrownBy(() -> new EmailAgent().execute(mapper.createObjectNode(),
                context(paramsForGreenMail("""
                        {
                          "to": [],
                          "subject": "x",
                          "body": "y"
                        }"""))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("recipient");
    }

    private String paramsForGreenMail(String overrides) throws Exception {
        ObjectMapper m = new ObjectMapper();
        var base = (com.fasterxml.jackson.databind.node.ObjectNode) m.readTree(String.format("""
                {
                  "host": "127.0.0.1",
                  "port": %d,
                  "auth": false,
                  "startTls": false,
                  "ssl": false,
                  "from": "sender@example.com"
                }""", ServerSetupTest.SMTP.getPort()));
        var overridesNode = (com.fasterxml.jackson.databind.node.ObjectNode) m.readTree(overrides);
        base.setAll(overridesNode);
        return base.toString();
    }

    private AgentContext context(String paramsJson) throws Exception {
        JsonNode params = mapper.readTree(paramsJson);
        return new AgentContext() {
            @Override public String getAgentName() { return "email"; }
            @Override public JsonNode getParameters() { return params; }
            @Override public Logger getLogger() { return LoggerFactory.getLogger("agent.email"); }
        };
    }
}
