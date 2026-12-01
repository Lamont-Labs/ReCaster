package com.lamontlabs.recaster.spell
import org.junit.Assert.*
import org.junit.Test
class ReferenceImportTest {
 private val svg="""<svg viewBox="0 0 200 200"><path d="M 0 0 L 5 10"/></svg>"""
 @Test fun importPath(){val r=ReferenceImport.parse("lumos",svg,"local test");assertEquals("Lumos",r.name);assertEquals("M 0 0 L 5 10",r.path);assertEquals(64,r.sha256.length)}
 @Test fun deterministic(){assertEquals(ReferenceImport.parse("Lumos",svg,"test"),ReferenceImport.parse("Lumos",svg,"test"))}
 @Test(expected=IllegalArgumentException::class) fun multiple(){ReferenceImport.parse("Lumos",svg+svg,"test")}
 @Test(expected=IllegalArgumentException::class) fun entity(){ReferenceImport.parse("Lumos","<!DOCTYPE svg>"+svg,"test")}
 @Test(expected=IllegalArgumentException::class) fun missingSource(){ReferenceImport.parse("Lumos",svg,"")}
}
