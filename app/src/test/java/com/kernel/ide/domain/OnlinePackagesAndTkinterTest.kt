package com.kernel.ide.domain

import com.kernel.ide.domain.core.PackageDomain
import com.kernel.ide.domain.core.TkinterDomain
import com.kernel.ide.domain.model.InstalledPackage
import com.kernel.ide.domain.model.PackageSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for automatic import-to-PyPI scanning, requirements.txt parsing,
 * missing package detection, and tkinter GUI window parsing.
 */
class OnlinePackagesAndTkinterTest {

    @Test
    fun `extractImportedPackages maps bs4 and aliases while skipping stdlib comments docstrings and local modules`() {
        val q = "\"\"\""
        val source = """
            $q
            import fake_docstring_pkg
            from scipy import stats
            $q
            # import commented_out_pkg
            import os, sys
            import json as js
            import tkinter as tk
            from bs4 import BeautifulSoup
            import requests, yaml as yml
            from PIL import Image
            import helper_module
            from my_local_pkg.sub import fn
        """.trimIndent()

        val result = PackageDomain.extractImportedPackages(
            sourceCode = source,
            localModuleNames = setOf("helper_module", "my_local_pkg"),
        )

        assertEquals(
            listOf("beautifulsoup4", "requests", "pyyaml", "pillow"),
            result,
        )
    }

    @Test
    fun `parseRequirementsTxt normalizes names keeps exact pins and ignores comments flags and extras`() {
        val content = """
            # Core scraping dependencies
            -r base.txt
            --extra-index-url https://example.invalid/simple
            BeautifulSoup4==4.12.3
            Requests[socks]>=2.31.0 ; python_version >= "3.9"
            Scikit_Learn==1.5.2 # pinned native wheel
            lxml~=5.2
        """.trimIndent()

        val parsed = PackageDomain.parseRequirementsTxt(content)

        assertEquals(
            listOf(
                "beautifulsoup4" to "4.12.3",
                "requests" to null,
                "scikit-learn" to "1.5.2",
                "lxml" to null,
            ),
            parsed,
        )
    }

    @Test
    fun `findMissingPackages filters out installed packages using PEP 503 normalization`() {
        val installed = listOf(
            InstalledPackage(
                normalizedName = "requests",
                version = "2.32.3",
                source = PackageSource.PYPI_PURE,
                isPinned = false,
                dependencies = emptyList(),
            ),
            InstalledPackage(
                normalizedName = "scikit-learn",
                version = "1.5.2",
                source = PackageSource.CUSTOM_NATIVE_WHEEL,
                isPinned = true,
                dependencies = emptyList(),
            ),
        )

        val missing = PackageDomain.findMissingPackages(
            required = listOf("Requests", "beautifulsoup4", "scikit_learn", "BEAUTIFULSOUP4"),
            installed = installed,
        )

        assertEquals(listOf("beautifulsoup4"), missing)
    }

    @Test
    fun `usesTkinterGui detects tkinter imports accurately`() {
        assertTrue(PackageDomain.usesTkinterGui("import tkinter as tk\nroot = tk.Tk()"))
        assertTrue(PackageDomain.usesTkinterGui("from tkinter import ttk, messagebox"))
        assertFalse(PackageDomain.usesTkinterGui("from bs4 import BeautifulSoup\nprint('ok')"))
        assertFalse(PackageDomain.usesTkinterGui("# import tkinter\nprint('no gui')"))
    }

    @Test
    fun `isValidPackageName enforces safe PEP 503 registry identifiers`() {
        assertTrue(PackageDomain.isValidPackageName("beautifulsoup4"))
        assertTrue(PackageDomain.isValidPackageName("Scikit_Learn.Plus"))
        assertFalse(PackageDomain.isValidPackageName("../evil"))
        assertFalse(PackageDomain.isValidPackageName(""))
        assertFalse(PackageDomain.isValidPackageName("pkg/sub"))
    }

    @Test
    fun `parseTkinterProgram extracts window metadata widgets vars and button actions`() {
        val script = """
            import tkinter as tk
            from tkinter import messagebox

            root = tk.Tk()
            root.title("Unit Converter")
            root.geometry("460x380")

            name_var = tk.StringVar(value="Ada")
            dark_var = tk.BooleanVar(value=True)

            def greet():
                status.config(text="Hello from GUI")
                name_var.set("Updated")
                messagebox.showinfo("Done", "Greeting applied")
                print("greet clicked")

            header = tk.Label(root, text="Welcome")
            entry = tk.Entry(root, textvariable=name_var)
            toggle = tk.Checkbutton(root, text="Auto-save", variable=dark_var)
            slider = tk.Scale(root, from_=10, to=90)
            btn = tk.Button(root, text="Greet", command=greet)
            status = tk.Label(root, text="Ready")
            root.mainloop()
        """.trimIndent()

        val spec = TkinterDomain.parseTkinterProgram(
            sessionId = "sess-1",
            scriptName = "converter.py",
            sourceCode = script,
        )

        assertEquals("Unit Converter", spec.title)
        assertEquals(460, spec.widthPx)
        assertEquals(380, spec.heightPx)
        assertEquals("Ada", spec.initialVars["name_var"])
        assertEquals("true", spec.initialVars["dark_var"])
        assertEquals(6, spec.widgets.size)
        assertEquals(TkinterDomain.TkWidgetKind.LABEL, spec.widgets[0].kind)
        assertEquals(TkinterDomain.TkWidgetKind.ENTRY, spec.widgets[1].kind)
        assertEquals("name_var", spec.widgets[1].boundVar)
        assertEquals(TkinterDomain.TkWidgetKind.CHECKBUTTON, spec.widgets[2].kind)
        assertTrue(spec.widgets[2].initialChecked)
        assertEquals(TkinterDomain.TkWidgetKind.SCALE, spec.widgets[3].kind)
        assertEquals(10f, spec.widgets[3].minValue)
        assertEquals(90f, spec.widgets[3].maxValue)
        assertEquals(TkinterDomain.TkWidgetKind.BUTTON, spec.widgets[4].kind)
        assertEquals("greet", spec.widgets[4].commandName)

        val action = spec.actions["greet"]
        assertNotNull(action)
        assertEquals("Hello from GUI", action?.labelUpdates?.get("status"))
        assertEquals("Updated", action?.varUpdates?.get("name_var"))
        assertEquals("Done", action?.messageboxTitle)
        assertEquals("Greeting applied", action?.messageboxBody)
        assertEquals("greet clicked", action?.printMessage)
    }
}
