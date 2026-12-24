import re
path = "app/src/main/java/com/example/ui/SettingsScreen.kt"
with open(path, "r") as f:
    content = f.read()

license_header = """/*
 * This file is part of Koda (or derived from Koda).
 * Koda is licensed under the GPL-3.0 License.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
"""
if "GPL-3.0" not in content:
    content = license_header + content
    with open(path, "w") as f:
        f.write(content)
