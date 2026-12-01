"""
Black-box tests for the running container. They only use the standard library, so the
same file runs locally and in CI against http://localhost:8082 (override with BASE_URL).
"""
import os
import subprocess
import unittest
import urllib.error
import urllib.request

BASE_URL = os.environ.get("BASE_URL", "http://localhost:8082")
CONTAINER = os.environ.get("CONTAINER", "dio-apache-site")


def get(path, headers=None):
    request = urllib.request.Request(BASE_URL + path, headers=headers or {})
    try:
        with urllib.request.urlopen(request, timeout=5) as response:
            return response.status, dict(response.headers), response.read()
    except urllib.error.HTTPError as error:
        return error.code, dict(error.headers), error.read()


class PagesTest(unittest.TestCase):
    def test_home_is_served_as_utf8_html(self):
        status, headers, body = get("/")
        self.assertEqual(status, 200)
        self.assertIn("text/html", headers["Content-Type"])
        self.assertIn("charset=UTF-8", headers["Content-Type"])
        self.assertIn("Apache em Container".encode(), body)

    def test_static_assets_have_correct_types(self):
        for path, expected in (("/styles.css", "text/css"), ("/app.js", "javascript"), ("/favicon.svg", "image/svg+xml")):
            with self.subTest(path=path):
                status, headers, _ = get(path)
                self.assertEqual(status, 200)
                self.assertIn(expected, headers["Content-Type"])

    def test_health_endpoint_returns_ok(self):
        status, _, body = get("/health")
        self.assertEqual(status, 200)
        self.assertEqual(body.strip(), b"ok")

    def test_unknown_path_returns_custom_404_page(self):
        status, _, body = get("/nao-existe")
        self.assertEqual(status, 404)
        self.assertIn("Voltar para o início".encode(), body)

    def test_hidden_files_are_denied(self):
        status, _, _ = get("/.htaccess")
        self.assertIn(status, (403, 404))


class HardeningTest(unittest.TestCase):
    def test_security_headers_are_present(self):
        _, headers, _ = get("/")
        self.assertEqual(headers.get("X-Content-Type-Options"), "nosniff")
        self.assertEqual(headers.get("X-Frame-Options"), "DENY")
        self.assertIn("default-src 'self'", headers.get("Content-Security-Policy", ""))
        self.assertIn("frame-ancestors 'none'", headers.get("Content-Security-Policy", ""))

    def test_server_header_does_not_leak_version(self):
        _, headers, _ = get("/")
        self.assertEqual(headers.get("Server"), "Apache")

    def test_security_headers_are_also_sent_on_errors(self):
        _, headers, _ = get("/nao-existe")
        self.assertEqual(headers.get("X-Content-Type-Options"), "nosniff")

    def test_text_responses_are_compressed_when_asked(self):
        _, headers, _ = get("/styles.css", {"Accept-Encoding": "gzip"})
        self.assertEqual(headers.get("Content-Encoding"), "gzip")

    def test_css_is_cacheable_and_html_is_not(self):
        _, css, _ = get("/styles.css")
        _, html, _ = get("/")
        self.assertIn("max-age=604800", css.get("Cache-Control", ""))
        self.assertIn("max-age=0", html.get("Cache-Control", ""))

    def test_trace_method_is_disabled(self):
        request = urllib.request.Request(BASE_URL + "/", method="TRACE")
        with self.assertRaises(urllib.error.HTTPError) as caught:
            urllib.request.urlopen(request, timeout=5)
        self.assertEqual(caught.exception.code, 405)


class ContainerTest(unittest.TestCase):
    def inspect(self, template):
        return subprocess.run(
            ["docker", "inspect", "--format", template, CONTAINER],
            capture_output=True, text=True, check=True,
        ).stdout.strip()

    def test_root_filesystem_is_read_only(self):
        self.assertEqual(self.inspect("{{.HostConfig.ReadonlyRootfs}}"), "true")

    def test_all_capabilities_are_dropped_except_user_switching(self):
        self.assertEqual(self.inspect("{{.HostConfig.CapDrop}}"), "[ALL]")
        added = self.inspect("{{.HostConfig.CapAdd}}").strip("[]").split()
        self.assertEqual(sorted(cap.removeprefix("CAP_") for cap in added), ["SETGID", "SETUID"])

    def test_healthcheck_reports_healthy(self):
        self.assertEqual(self.inspect("{{.State.Health.Status}}"), "healthy")

    def test_workers_run_as_www_data(self):
        users = subprocess.run(
            ["docker", "exec", CONTAINER, "ps", "-o", "user=", "-o", "comm="],
            capture_output=True, text=True, check=True,
        ).stdout.split("\n")
        workers = [line for line in users if "httpd" in line and not line.strip().startswith("root")]
        self.assertTrue(workers, "no httpd worker found")
        self.assertTrue(all(line.split()[0] in ("www-data", "82") for line in workers), users)


if __name__ == "__main__":
    unittest.main(verbosity=2)
