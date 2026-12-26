import hashlib
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
from tools import release


class Channel(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        folder = Path(tmp.name)
        source = folder / 'test.apk'
        source.write_bytes(b'local-test')
        with patch.object(release, "verify") as verify:
            self.apk, self.index = release.files(source, folder / 'release')
            verify.assert_called_once()
        self.meta = json.loads(self.index.read_bytes())
        self.visibility = 'public'
        self.prev = None
        self.published = False
        self.head = 'abc'
        self.existing_tag = ''
        self.tag = 'v' + self.meta["versionName"]

    def fake(self, *args):
        if args[:2] == ("git", "rev-parse"):
            return 'abc'
        if args[:2] == ("git", "status"):
            return ''
        if args[:2] == ("gh", "api"):
            path = args[2]
            if path.endswith('/commits/main'):
                return self.head
            if '/matching-refs/' in path:
                return self.existing_tag
            if path.endswith('/releases/latest'):
                self.assertTrue(self.published)
                return json.dumps(dict(tag_name=self.tag, assets=[dict(name='FridaPrint.apk'), dict(name='version.json')]))
            self.assertEqual(path, "repos/miri2577/FridaPrint")
            return json.dumps(dict(full_name=release.REPO, visibility=self.visibility))
        self.assertIn(release.REPO, args)
        if args[:3] == ("gh", "release", "list"):
            return json.dumps([{"tagName": "v1.0"}] if self.prev else [])
        if args[:3] == ("gh", "release", "download"):
            return json.dumps(self.meta if self.published else self.prev)
        if args[:3] == ("gh", "release", "create"):
            self.assertEqual(args[3:6], (self.tag, self.apk, self.index))
            self.assertIn('--latest', args)
            self.assertFalse(self.published)
            self.published = True
            return "Simulated GitHub Release"
        self.fail(args)

    def test_metadata(self):
        self.assertEqual(self.apk.name, 'FridaPrint.apk')
        self.assertEqual(self.index.name, 'version.json')
        self.assertEqual(self.meta['sha256'], hashlib.sha256(self.apk.read_bytes()).hexdigest())
        self.assertEqual(self.meta['apkUrl'], f"https://github.com/miri2577/FridaPrint/releases/download/{self.tag}/FridaPrint.apk")

    def test_publish(self):
        with patch.object(release, "run", self.fake):
            release.publish(self.apk, self.index)
        self.assertTrue(self.published)

    def test_update(self):
        self.prev = dict(self.meta, versionCode=self.meta["versionCode"]-1)
        self.test_publish()

    def test_stop_before_upload(self):
        for key, value in (("prev", self.meta), ("prev", dict(self.meta, versionCode=self.meta["versionCode"]+1)),
                           ("prev", dict(self.meta, packageName="wrong")), ("visibility", "private"),
                           ("head", "different"), ("existing_tag", "refs/tags/"+self.tag)):
            with self.subTest(key=key), patch.object(self, key, value), patch.object(release, "run", self.fake):
                with self.assertRaises(ValueError):
                    release.publish(self.apk, self.index)
                self.assertFalse(self.published)
