package com.example.data.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayOutputStream

/**
 * Penyedia logo resmi Institut KH. Abu Zairi yang tahan terhadap sinkronisasi repositori
 * (membaca drawable `img_iaz_makalah_logo` bila ada, dan selalu memiliki cadangan PNG tertanam
 * dalam Kotlin agar build GitHub Actions tidak pernah gagal karena aset biner yang terlewat).
 */
object IazMakalahLogoProvider {

    private const val PART_1 =
        "iVBORw0KGgoAAAANSUhEUgAAAPAAAAEgCAMAAAC9wg47AAABU1BMVEX///+2/7Zt222S223b/9tttklJtiRJ2yRJtklttm1t20lJ20nb/7a227aS25KS" +
            "tpLb27ZJkiQktiSStm0kkiT//9vb29tJkkkktgAkkkltkm2225Ik2yT/29tJkm22tm3b//+2tklt25IkkgDbtkn/25LbtiT/220kbSTbtm0ktkn/" +
            "tm3/tiT/tknbtpKS27a2kiT/tgDb222SkknbkgC2kgDb25IAkiS2kknb20n/27bbtgC2tiTbkiT//7bbkkkAkgBJtm1tkkn//5L/kiQAbQDbtrZJbUm2" +
            "29u2km2SkiQkbQCSkm0kSSS2tpKStra2tra2tgC2/5JJbSRJkgAkbUkAbSSSkgC2bSTbkm2SbSSSbQCSbUm2bUkASQDbbSS2bQAASST/20nb2yRtbQC2" +
            "/9ttSQBtbSRtSSQkSQDb2/9JSSRtbUltbW2SkpJJbQBJSUkrAnW/AAAt4UlEQVR42u2d/XvbxrWgaRtUyNggAJEAEmgZhiuSBmKbRSSRgSlBctnKrAhJ" +
            "VZe3ti+Vq7q92bS6cZz9/3/ac87MAIMP2alkk5KjeZ7EIggC8+KcOV8zAEql23bbbtttu2237Tfe7ty9e/eesuxeLLCVVz77rFJddi8W1+58fv+zz+6X" +
            "Hyy7H4tqyr3PP4P2+W9FqdXy5ysIfL9cVpfdl4W0WuU+AX/2eaW27L4sooGAP7t/f2XltyLiB1VQaOBFIVfK1U9/GGuo0CsrjPjzirbs/nzspt+rAOjK" +
            "imGsrqJS1z5xpVbqaKFXV1YaKwRcqX7aSm3WVnD4rvK2ch+s16dsqS2IOFbuVwTxykoFIq7Pa9ay+/XRWrVMFmt1ZbXRaBAxfAJTvex+faSm1CplsFgo" +
            "XsOo3WswpV6pQPzxaY7jWrVS4epcsRXFtpmMQcfLn+Y4LgPt/ZUvAPNL2wH9/pKNYwpAlt23j9BU7oBRvl+SRGsNkjbGmJV7d5bdvw/eamiRibBh22SX" +
            "FcOAz1+souH65NIIpYb26jPyRhURayjVCgKD5YLBffeTMlzKWrV8n8l39cuqLjY/qKKpboCAIQT5pEx11a4wh9RogIGWLoSNmyiTuL/y6Vgu1OcK2SuI" +
            "N6qpbEEtA26DvFPl03HHmsEMdAPlm8mO1C8rGHQhb9m4t+yefpgGtokypNWGYTeyyZFSRV4w1QBc/jTqmEoVq9D/C/XZtmPephl/bax88QURA/MnQKzcW" +
            "6nwjPBL+6tYoXVd/KXaBjknijtvfuV2jQXQKxRwSFap1UouSc1giQTsV6muLbvHV2uKDRnhfTLQAPx18kWrLe/UwO9Jq8v2jZaxCvJd4Q64kfI67baZfF" +
            "D+d6Oxvs6IK9UbXOVSymWuz41VOy26TqcrE9vGChJXyFbfXBnfqfAMGA20k/qq03soAZccgxGTgbuxmVOVxLuy+kVj9Us3rahmr9fz5A2qa7AABGOuGx" +
            "pkPiBcckjf2F+lvzM7vd4jeYPigHdCYizSV26iOzZrXL5or3LpLgJ3PFmpIWEGy9XgMtbMf+NU16Np1YTXzqcFAPz4Sb8pbfn6d4bR4Gpdqd64KRjVEP" +
            "YZA8r8953e494TPzWMS3WbAYNWV4wb5pxUSb5uOmEwBfDjXqeT0lyl6jYQGX9ZvlnuWOG82H87kxH2TQb8LQJvpIjVr+yYuHKTJp2Qd5UlwACc7ri5yY" +
            "C3vgUR9wbD9A/t7/AneK1uErGiYUCJ6ULDaFQyqjkMCHjYQ53u9Z6midWKHRuuinZDiMEhifFr2FnjY274BDzyeo+3tx/3tnfSDki1Y+KVG1K7Ve3YPj" +
            "dyBQ6IoUNGOIJRvP14GwKuUWoHLIE0hDu2b4Llqhsxr21ns9vdHWGZzb0eEPcw/mimdqnZX/JxDMA3wB2rZRZQQtRkGPWsgLuJKwr2eihgJE7twkTMTXX5" +
            "2icSql2OHZKRCziGnQRv5O0RLvw3TI/jKkZc6zSOy9ddqR/UY302GskUg2DsyPIc+ggc9ra3O2lTraOMn62zcXy9nZNii/wXLXT2WxMJO4mN8jCgDr/d" +
            "3u75acNVsiWtvs41H4VlSCzAysWGZjcEgUop0giJIQDJm2r190RMQr7GExJqOTHQbi2X4LVwzIYpC+WBPn+L8UcYpHdXakzGSGxc23rAWHLAeUU0O50UM" +
            "BKO/N42jGLU9I0MMYuqmeW6pqb6jpHY57wDNbtkofy++LyL//NoI8i51xmm3bFmxyJeuZ7rAzS7whckgULnnYlHguy1xWDlUw+ej3LfBuJekP6B6sbE1z" +
            "IAUcoVml4gfc73Dz0SQHWEy9W9Xf4vavr29oUyJltduX6lW6Vqx8BuvsKhB+CBIJL0xUhttXd5iBmQSpNz6qd/xOoBzDtdO3dct9EBf7FODinXuVa7wyJ" +
            "nbrLMUaf9B84+JAmHaKs7aWK4iLFW29dsuZ4qVTjyvCOU7+MtiLJ0vgE88B/Et0C83fvjH/8IkvazmVNcATGuV4yJA5jz7leKHdK3W487e5y3hBYbgNmq" +
            "UnNjp8eBe1nn9JV7PYdxTcoIc5JoYkC1vRX2RJBldtEyg9HS+QaKuLZY5qSnfquiiKlafa2Wct2pIi6OX9fOdcsEHLLCIR+hJulwD2B1bpZH3g66YvTIn" +
            "UzIVbNxYrFBAde18cb1MlszisA5h9T09jrMz4rx6fn4uQNfPY/9UFsA5+oBmktTqVTkqi+blDWLRRwk4Gp2sbe50emF29+CvooZ8G4nJDoA1mNpDts7HD" +
            "hbD7AcodQQf1yPpeR1g6YI15+BQme/a/p7vXBrC/RZRBx9n0WTIOHnoNICeRc30449P1MPoGEMMl5dMarXYcpJrRrI+wwkPHGyX2KSv93bCjvC4Yy8EId" +
            "ziC6339JjYHDVaNkeh3gt0vUAVg5Ad2yUr8MKEIciLJBvo+H8KfOd6aH6Au/eAd+ACr4d9vbQGuutYbKYR28FKPpwa5ukL19RxwUJr9Oyl8qyaaE7DQIG" +
            "Ebi1r7O8AQgMePdEfj/sINF2yGyx2WpP9WRv0IYwZOM7bbgU16VhjHf/LF3Ed+4Z5JKeFaXAoz3i7ezFvDhQMU9gAh96B0BmCvcM8QkBw/epidSSYxsix" +
            "ry77ICrbJBDggFs5DxSH+xxb6sXijGp+2itQsgS5Knw5wdB4HVHsGW343PgXpDOFbW4HLDs8odixylSrgYtAijBS/whArdl+fUDrGV2vL5e0ukHoPJhL0" +
            "gZLkVzBfFya3pKzYiB8wqNAgWF5uI0QXw4RlOFSwT2cVj3/EBnOr8FzOi208QI/N0XoNPGUmt6OO8NvN81Clyw2QXgLQDh6jsKySb1/DQvBl4w0OEyAHA" +
            "p8HEMwHXazphq2+WlamOZ9xwrGEOvYKzrOrluDNtI2Gk/Zx/1DgPutDM1aKz9wBdsXOstzI3DEAdyN3VpbVJquLzLrAVoeH6DgHMWS+/4CBJIEfQW8PpZ" +
            "3tIe6j0A6/RpBAreI+LeXmpPLeKjeHWJ9xzjwt8VymbypqQFCVAold1xdIbZ8VsiX72NiOKL3Q4RwzBOl7AVo8GdcX5KY1FNERbLbeQLMMgR+rHlMVFVe" +
            "76IMBMzbWKAhc5abOpTrZq0P3VxqrZLK1BXjWUZaqWOwOiC8xYLsgawPp3dGGsDDVNHRFz6YVyhHAY9Mt1srWkfQuzuDg1jsGPpqh5EmM8owDTqy8maaC" +
            "n76vp6rkyJ3RnhyEx0sun15Bmk/qGeAAe+v9Pz2bXpQwhm7gxQwNtgqVPVAAypn61/ASIeL8dQayjgdbRYRykzYlo0cQYGKxFQs9Pb9pMS3fGhznYFYR8" +
            "cIDI3bh564xZ6bAhAwKfJzvjPR0SMOr0cs1XFBxcQsCMPKvOkhDa6FzK+VgvZIDH4S85eiSoehtP8Oy/EdKKLvGi6/NQyckcAG0up2SoVowEjGNKGdN2u" +
            "iY5Xb/OpkyYBN8Ep+XneUm4sdsjOYZZF4zhdqVbtRvQM7ZaxlArm/0EBA/B+xkTT6PT8HSZQvdVCvfV2drz8IUw9u2Gvt9PWcWIGbTyGZb48iqsNlxJjY" +
            "xkrMWm1HSbmUVrADAKAeU5Lyd/zTnujmT+GPsxsGEFMuYP3uwAxi7xToxjCLZd5piVEW6q7QhrdiNI+aUjAHT8VMveDRFLmbrIZFfa5nlyKPgAzoe5SNWB" +
            "ry0+tDXAQGIMPd/EirjVwKeW6m40qDwh4Lwx3/GQ2sBXECg3ZoBiXOm09aPHyj4UrAra2eJDpdbYwbwo7LengmstEvNJYfFW+3jBAwJGbnQveHHHg3gCE" +
            "zOXaagk5DQM/XgnfwvXSZsCR9BYaKwyr6ftRBx2TlG1hU2cCePF2Gu91JuDMEI6BseQqpoPj+9AALw6wTZ8WiPdbx3QlYJ/mAcbbISWKlG2gc5LNloWDGD" +
            "3T4oEfVAj42X4jXenYZauDA3SkW5gMtqk+KcpWQ7RELGwGVyWtiB8FfgDAHWLss2uDWRR4YylNVECnnz1bhzyisuh5lzU0WeiUMhqtc2CfgKENMMASCs2" +
            "MLwux+3vhIFnhAvQ+RGB0oXhI2u+wiEsuYaoE/B8Ft4187FamycJo3XXT2/UWAbdjYPClQUvMOnBng0O3DzQJcACBCc7FsKx5j20c+sgbpoKPvyIwhO/f" +
            "/H6xvIpNTmk/65RKQy8FTNBxDnDQIwGGwcj0IO3dGgiUXX9ne4DAffRGPgfWGXAqL7bdFwTcWHCOuEaFYgDeT1uP0ZAxgDZyYCpzmAJgi64DqC+ybIsbAI" +
            "b4hU+GrQtRZRxejfCqhL5csq1ijkjAiy3JawQcRVkvPNpgwC2fqhaML+QAQw5Mqk4GWGe/8oiLgM1gL94fl3Hhzm35xDSIi1cKfcSmVDmw20ifV/cYcN9n" +
            "BodLlADMpwOs3Ay45OGfwMoBg6NOgGlqRvqIwBP32f46rU1epE6rbAlV5LrZe3T47K45ZFrLgckstwYAHPoxcOhzhwP2emurI7Jnz5cIPbxugz/IZ3a/Y" +
            "8ALXeWiGmzBnZu5CQuBxfKroENlWSDbZgD+X7CS0d4BO0zXYY/vqiNvuCeAQTkS4BFetYF0561VdV8w4MYigTXB62bcYSte4W+OvKlP1gnsEc0V+tvgkzn" +
            "DhyEDFjGjHgTMNOnsh00Z2PRCfytVzauhhIF41V2kJ9YauMIheuFms5agLeX5wOx19jD2MEnJgdcz4V8CDve4REWwIX5nPpTDZ5Mm2CRgFSRMIl5f5IoPC" +
            "KQxMQTgjOUIfD81YWAOW3vhX/DeJL0z+MsOTpF1SaX9ePHKgU/RRcK4izFX3GAUD+Sk2BLAzxYZThPwevTixfuAUSkHO1iZAgH3/BaY5dEOabDQBBOjUJ8" +
            "Ksnz1pQBmAThGZPKqDyWW8CKBnRg4Q+f7vpdZeDLydzBy8Abb25Q17LZhEO+0xapLCKKxYG/qQ6/t9dmq8Ta7EvRJB5325XD6ry+Y1WoscPmDSavFIHF48" +
            "df0F2Bwwk5WxD6V84LB9oDVOtpwVaZxOuH3BgOMpQK0byhos8uA9ekB2boufNGRgCcAzEKPxQHfoXkeAM5OOaAXkcvRJRq7vRZ+syVSheZQH8UAHtpuECA" +
            "mCgAM0ccoCHhFgC/FDPyBbKYhJebAi4s8KJKGXNh10+uU0ALj8NSTTcM2GFkPC/Nb2eXQ1CAB9qc6JscYjYAd7w79drrAicDSER0ExjVDC4w8NJY57EeZR" +
            "YYb+BhQEVFgaMfvNyh/BfyBp/qltbz501pkGNSjHu3AhaKUl6RWTbdgi0SMETT+/vPFhtNVwVwZiGL3mFBIxhd3TRNvQ/CGeBUt4nxIqll3wu8fl8szzIPg" +
            "BAL0W2KvVlylQXuZ4AnAnhxjpiAnwFw+iKb/UAA+3sPNx52KMwCYGZqmZfZQxkG7dgDMbxASjZSeCUsaqeBbQ5sOKVFNVtIOD2M9FbgYTJE6Z8vEHDyBEc" +
            "oy2r3qC65wxekeQM2hWyibxLEg8wqcRjfMrAa"

    private const val PART_2 =
        "A48Xxatw4CiTKz0PDrqdwYDxsmLOFqszt31etzD3WJ40ZQmjN2ABSNNnv8KrxeMqM4mnh768bDwGXpyZptUHjX000qnZsAP/ABEY6SBO/yEyBpPEPItJ1" +
            "2DA04N+b8DKGSMBHKLJwz31aRB4I+aNRilgy0HghfolCTh1yk3/oCTnwUCGZnfYHME29jSL0Stmlxjmf4aDHmn0BsuSfdZMCjd2enud1jGS6nM50gLgiA" +
            "WXCwO2GgK4mgMeYY+3koZszY4/4KEzK2v5DPgAPSxeB8vzaeAPiBe/a27A0MC/8XqMpjKwUkW/hMCzhQG7AjhtpKfTA0z8wRUNYhFjsX0Eqf8p6/IQNB5D" +
            "SZxOMuc+L9RaHQJGdQYvRbOHT/EYod/GaFSfpuJzTQC7+oKAVRdXsuSBSTh6mwGj4UIAyOs9EDC3UhtAhMDoioYvfT5x1uQld/hhOEC3XBpSCLPFVgAMp" +
            "8Ni4EWFWgS8ngMeMW3snxIxd01gscwgjr1MrILAJ8z2Te+lcM6jGBj+I2n2eakED2gO0ytNGfD68oGHDNjse3tkdKHLmOGZLRibIDazr1tNfTQaep6Hy6F" +
            "bGF2xzAoEnwB3RixpDEOKWUDh+0F6Td4SJXySBebulcQIH9E0j1gShLWroLNBST752KnvJwtPWcUagAcEDCJHCYevUPUhnkkBnyxDwo11cA0vUsAQH4Qi+" +
            "4d0fjjUKUsYdgY0jW8+9CmqFBWRIQRZ8eyhiVdoK0QfPsBhe0zVv0E410v4IX1HwAm6JZx+iBZVxqvFwPIlxukxP9Tjj7wm2fIHVKLBiUMs4/HUFtJk0N" +
            "jnYm+IpckneR1yVMdtrBL4e5t4uJbfTcWa6owD7y8aeN/OAqfKbbSxTSQ6y6RQ0XnaQLW5IA7U+sEcCQ9GHknY6reC4NXc/x53aGeBJ4sG1oqBceooTA8" +
            "3kOOAD1WU/yAx1wFkC/L6YFPXaQiMpvGaDrPJskjf302dXrXx3AsGXs8DY10SAg05RjD3iJESpT4apAGfI8SZmIH8SI9kqmHaypzNTK/Vgqu4ROBU7qAT" +
            "MESDYu4BQkcfgy1KlLwBNj4l3HoF1mlP4hWDuXkwPc7wbkz99BZrLIAXVfKIgb9KAUPgQcFh2xuOwN1uMF8Km+hG+BYDJkdjYmnAT25qABctLlqQrXxB5N" +
            "ZOb7GchQO/YEN4P50dQmzMomHQ45cvXyIfbIDQme5ewDLsgMWSowBdjmTfWvENal6qAsi+yzwMchnAUaNRDExKy5BZw+iSFVkPgvkcYo3/0ktNZrmT0qsZ" +
            "TAV8ZzDPAvsXAEM0v6iiFki4CBjSQzRMIc8bYuIOPbLDet5vHUBrYpw8kGu5Iy+Zd9kZzOlPK17oBBqdcXVLAN7nKp25PfrQjxMlKl8gvv8q2E1PvvRZ3" +
            "Bkv3Oi/8mNgyKsCiqpac1pmjXY+e58TAJ/hyRvZ9SWLB37OM8OBACawYT/lqah0OxiI6Qn6LBwP5FX+AdvaYrYeCyjZJbcceH35wGhyBpTVsiozVTBGpZY" +
            "MPMQgEnYR4fFw7g8GQtzDU99nXsnkKg154yC7sFypMuD1hQOfZdeV0Ho6Pnh5uQN6GyTAJua5eE148GS2SN5iaXUb0JvZ42XCjgR4kRJejwqBWdbDI4yB" +
            "KElteiI0RP1lzpqLFMfvIJ5K7PuD1JosUmg/yJ6eAUcNd3HAEfEWAJc2p6TQTLz+/NgkYKGULZ+7LK64XUwo/Pkm/xpMgC8HliYogx9kQ00B7LrRwqz0xc" +
            "C0XIlCDNRnnTZNmcEt9dvMPg8Gp2SxdBjpfwuTmvMIXbacJ3hUDcrdOhADuwsHdgrqpMfBFIOsl35wwE3vlCyyqQdC333ytWbrJWmB4KU6SUsasCM0+gVz" +
            "rHwMR0uQsFN4S5w50iGYTgyVHwSm7gWxPWM3ZZlTEnds0PB6+K8lF6TP/cRhyY27JQBeWGi5T7w54OI7ArF663U4LvosipxM7yUv4vIW0FCQ1jxtkMUKrg" +
            "fwfiGwfvj9ceYxbyXT7L72/VdCugD8khgP0LpNkyi5fzpIW2SmAEHR3V0cOFpc8nABcEnvB+0WzXezNuz3vbbvy9kErxDgwg2/nTy8oh9Q+JXcfav7NNdy" +
            "XHD6ZUjYJeC/58dwMJ0OTue8nZ6esvBykODy1GcIiZN0k3+TEq0k8TWPqYzpZ1OnNLC7MOAzGsMvCoCHwUsOlohVFq//ihBwgCbDF6e88ctXscvtB3xKpu" +
            "B2tgT4aGGBB64qffHi70cFVhqMLQunZanGfwScUm/Lo5MHmEmaMAqYL8+sfRDAX/0dJwHcxUlYUTXHdo+O/j4psMtm+3RQ3Hx/KqQ6nMr3FrdY9OUfiGd" +
            "e8ip1kcVC4MnZ0ZFrO5q60NseFMVSC6c6zGFHHrUSbxA/MGy4mbC0eEASz7voXJ8L13VhU08s5To9ERBjplc5Zt+XhNrfjPftwr4s/OK3II6CV7SleAAvn" +
            "MVsQnvvc8vMoZcHlu4TFTeUmseBuDRiwELCPHiFxYOd95/F/DV9uQrrCFp3OBx28Q/znadqttpBoQemZonrMhU7CIuFRm/gv4Yx7L23L11s2JWm+RGwd7v" +
            "dh48ePYHWwfbw4cPu7jtPY/U3p9Dmp9OXAirznPCRJ9nvAxK6zjKtgX8aXPzoCnO3+/Ch51Fnnjx55D162O3ulj5gM0d9z3vodZ4k7R/QnnjQhn39Hdgm" +
            "tWHikYODY10HRdT7/YC0OU4oaP9jvqEg7WfH04c4n97Bs0ut8wR65w1HH0jO1u7QA5k+ybV/wNX1vG7XfI9GNZPE0MflV9hl5mkh2HjFtrdi+Q7SSYVE2z" +
            "S7D/O0TOlQ77q7H+KBJhANd54+hcPBeR5DQ+nK53r0CK+Gd4Gc2eMqRlM/sV0p+/361d/w40uaJT+YCt3vFhwIT4Od6MhXnGkb/dfpPMU19VfEbY68jaf/" +
            "/d9wuF7cCoT96FF3WChm/eDYYqlCcXv9t7+9gouAXqo5jMWbq+rAsAADIq7041iuSacQHJA3vKvptdnqPOx0HtMDr6jQzOuvYa+T16pgmD9Xa8om8acXEL" +
            "9+DYeco1iOp6dcBebZAGs3aOeGFO9S6LNlnfQoX9jlH14nuAKxOdzAq4hrgLcSjWT3huIDgx4/ltTr6dONjWzNHDDwRhZKBi6QMRzye7zLR1ySeZDVyuHG0" +
            "6f/KIQVjS2EI0E8eeINL0/cJdow3OLLRcUiWdH7kFSJ69ljGOgbo2z+zybxzf6FwC+D1nO8U0DQb2Z4R92Np/K47cmkdGMI659Y+wdy7v5KvJx8N2jqZMC" +
            "1mf0j5lB491C5WW8e4+AG6+UVB4TdeV6dEfflDzrGojzhOM3eBNTsk63iwHQ3I9p2fvpQaBvNQ5MS4kLOTv9SMobwsNPGh8PQZWSaEw7YlIKs36TcLB5B" +
            "9/DkYbfQYosggwXK8QHw8bSjILZWelo9ut6jR4KWHuQaZi7aluiGEIof7nW8/qW02tR30csHgZ9qWV46GzPd9B/KeVh0uI3Tlwz41euBYH8FGSGoOwr79e" +
            "l8ntHmIbNV7L9eb0uC5H9tyb1gRT+g1Zv61Uy1iYXXDR4s+OKMksnAS8t8/xN6mH+nPSx68o43BUeLwK/Z73EFYrNPZWysbKYvU1Nv4ysgEJbp8kUmDzE9" +
            "b2Ooj94XAP2b2Luj4xaJO4xtJFkvn9ab0WOS0Vs/6bHnkBac2zwIgmkiC9qlz1JBP+vTTBq8PUJGXJ+LdCuHGwSt/uhjZA8kJIiAMdf1uQukToRxY2EJa9" +
            "2iLpiQUJxikW/zgNUjh5D8voItWVNndsVx0FEM2A1NYcZA8+umfxzWuCsQ+Ht7fDjTMPITTQ8ZL7fXhVedJbH0VVNvbfqvgoNcXGp6njgOwx1shVKuydYl" +
            "B3teX/9Q+QI2hbWir5r9Az5zktypwB1FT/BeJGQJqxVM59PN45yEzKEIGvFBc0yJUhaDeA/6hQ7wHd1+D2/VxhdiV8rValUrqJeZIy/Vidg99BLFbg8vPr" +
            "55uDnfbBX5D72dBMkhX3TKqpixHhdEzIqqQU+rZeq07VyCuG6zH+OL26vV2pqqZq5bU/f29iThkhjgL2kgZ15TITXr+eFB/3nR1zpZK4bLLqMU2uENMXue" +
            "nk4DFUVV1RrAluMeX6aAq9mVdLNtu6plXnYNxiXWMn73IPzZY11G5IPiUmvposx11GoLXmaa/WSFDJ4kN04UrQody/T1Uvdh5oCZfmu1lKDNZl9EJjzEo7" +
            "/jTHLvYiEXNVRnBsz0heUEQpWn7X66aKdomtDiuK1cCXhlBV9awZqArqkPUsg6uFdWwJC6FzIZIfG/YUjNDT8Rb3zHFwXtAQSerZQ5Vx6s1aoxZtw//ON" +
            "SwPylq+zV5zIxjep66gFeJs//xN07g9h6QWhbVK65QL6BGLyxVGN7mIlM7tRlwfLX0a+wty5WLveSV6uSv3qSct+tyZbb1PusLBuGYm6JBSL4bJZfq9X6R" +
            "lvgxvG6iKZS4cX/VWt3s7gEzP6pVL66THEL39qYjIr0sfESrBh2yluZIzGWuR6K2Cv0/dGvOeGIDf141SITLQJ7sqVS1Cq3URnVW0mAL/eqZrVS0FYk5Eq" +
            "5DO4qOXZzRNNKPos4k8II2K73Z6iY+fbCMJsB4sNspMulrGlj0uXVb775ZnWVC5UR0yd6xPglnw5wp3oRcEIOwyX1ys6hJ5LIxFVhTp2vy2UbWD56iHyYF" +
            "OeppcYDCNcwYsZVaqTK8ScCvuQTApVq4RCONUigl2vS8c3W5pwbG8lb9bI3auTaKOikqkfs1/OptI5JUe9WvkHNXU0B59tlX7eu3K3wx9CLljNenBg0O" +
            "7ES+jGbAA1FPEgYwbsrxv1W0PNlXnYXUxJnY+RIsKI1VjKYDd7gm8s+W6xGz2N5xhs9ia6Rp6bLbVSlN9OYrVjCIubEkPBdUzIBT/4k3PkryYMrtXLDMPC" +
            "1B40CRtbJdewtttXL3u2i4LMcpIYHa4i3xmaI0TcnNtvsd+TUhsm4faGM"

    private const val PART_3 =
        "yaXBPq8kYKmEwKJHQ5yaMTcS2vWkf/TP5e8ctxkwPpWF4fImlCcGZtf797XEfumQ+jHg19w9+/5Fhstsp+dVB/7Up/o9a+o9oauZJrrzLNXWr/CQnouAE+" +
            "7V2BfQ+whsW5MezjCfJxIjGRfHXDoPTON959LjpJS6jY+Dy7E+S/eIPjLgRuPyL+zBh0hKqrKevaTr7EVXsU1D4noiZbyhUC4/BZkyLOdllbJkP3nuAf2" +
            "QnRWqfPqckNcb0eVXM1UjNoYzSlM4rlf5ex4b0lB+PkchY5HytYgQ8yc5ZryvqZb52oefxKMXgqrGhbiJJDIafQXgGtedd9FKQ5qbEsOoxo5Z/6/5KU6Z" +
            "IQ0h54j7LNV6zfY5nc/jKolavWDQPntnnxpXeNi2ahQDpwbyem6AGXYiZf3Af8louJAzSq0nuMhLE01CuvYFwO9EXm9c4Yn5SvkCCadF+9133/EtiSX9Mj" +
            "6rGYCWMh5xa23SzIBs+evT16en89N58qX6VzdloHJG80Kla1zhnQjKXdlAp44rMcv9SaRRqQqDbR5v4kJTrtaBvOjdpKAMabFaHRyLr7Qqe7ujxJsM2vcI" +
            "2L3KM1zvvN/tFRkw1qI4rTCJGJlBxKfSMO6fgjqfnjLeTYGrVum9f/xoz97f5Gvtuld5trji8qXR0X7E2juRpRPjv8l7gvTNHxkWEL+UbmPypv5rJt/Tf2" +
            "7Go9fGIDKjQEVtv6BF7tGVHqauxQ2Lvg7WB3mMV8yNG7/7Tqi7YYtM3NKDOUPG5Vo6vwxeIt/NIU8/FM0WtM/e6RCpF9Qhx8HO1au8p1fhzYtcuaPWMLR1" +
            "XTfiF/Wd6h3n4iBk0uvXg1OxCGvTn3PeH2Lx/s5ucHV+j0zdhl3VauqdhS0zVRR1TatXKyDwqLh/fFCJlyOBgeIynrKJ4P7c5+IV5QFTFZ6I6GRO+j++Z" +
            "MGuVrXcnMDimqKqmmM0XFnS6+v8b6aZbuwX+3wgn85bTVyuxj+d/kuYsbUZGwrfEW1yRDE8Jw6yLgk1w10DR1Kg3qTY7kQIuc8g59PvS6Xvpww3EJNi6m" +
            "TmCl2hQ6XUt3Y9SGVmDWwaPilX0kH+LDf3979TOPE/58wHjUbCG/HIWfldhbuA/cQ2EC2kYAte/P5vYVdt8mL7Urfp0dtCyAc/Mk5mtH8Uy/5Veu3Mesb" +
            "XvJCC1OvasPjknsm9ZsRi9kOfz3/4QYze+ZxbZ+0rlyyV/Lszt3p9JZtm1pyJK/ktRE4en/98/uOciH+Y/+t7zotvjpJ46ZYVsFA3glY0sGJnZ/spZP6k" +
            "Uevgnz9Q+9cBN1dfYSiZSPfsbFJd/PuUrtzQihmSlPH9l0xDrf4ceb9n5hmzfDfBjeDC3BBNLoKu2e5+LGd8SwLb3v/hxx/FMjTHxecnc9GeRZOlvl/4A" +
            "yDr2tgVKQiodVWnzfr337M/KDNa5xdk5mj6zcZlTR0L4hf7Z3wgiwcu2/sNV+jyeOmvgP9gTZuccQvm2qkSW5WeCErKPFvea4U/RlMgIDljAzl53IlVZdp" +
            "+Ftn163Vz3QdBdlwmZlfkT3coEoWN7mWWVd2EBnEnER/RQss1FO/ZWXqC+VNr6gQUOzpHGavjKIIPk08ZF5uiuWfn7nmtdh6dn7k3K3q8ZNNsGMxG4+zsa" +
            "PJpGeYLm6Wh+QLxLudV4Etp6uSTH7tZ4t8Y7227bbfttt2223bbbttt+w02xSx9nbqXL5viKHgDZXqjqmnHcS3dspT0wmFFEasbTBN+yr81c7PcJtvvf2" +
            "Dz12bynWUqcYfg2F8XH/vSzTrWNK0uTwVoqWKqYv1Zq8P3/5NsOdGc8Ww2rrMbZhVtXIUdYKd78A/+pdVZqdY6gY/1+hrrouo4tEKjLje4Fl//iTZpJ6I" +
            "Hz+Fn9+oq/kqpw7Hj3/AlHlfNSiznPJKfxaZo55m30TnnZ9L3xxN8cpxiTX56Q59P7MgwbLtsRFFklMvj8eSnoyPeeW127k64+A9ns8lkPB6Xca0Q7DaGH" +
            "xiK6MG5/GTntShi0xPqDI4Nu47xN7bjOOPJ0eTkisCl+rkrL+ZT6keT9MMXteg8+d6a8ZU7J87PtOHtoQ6KpyhrAFCHPyxLPZxwYNWOZuLqOW9Vi3aE/Wy" +
            "8IdZS62OFnyD9Ymcl4muxVBt/Az9yAXgNj22dOFcG1s4jea0XvsHrPKXVWhQlwNqZWJylMpS3XDT6+JeZ+NlhKQY2xPNl3wqVHbuueL8fvxi1KHLlM1qRy" +
            "+75VAXcLJlxP7lyol2PMsDZV6WngOv7AthKF6zUcRQD6wnwLLfW10mA+X618zSwIoDjBsAz3gfrymVBAG7oyUeUcBTX0nPA1f1Y/zOW245yb/1GCeeAx+" +
            "du5g2OCJxSabcA+MO9fAmBpeMrVcM4wyETbzlOA68bD4oOoxrFwLlHJsOFydy0kFXpIuDowwFrGeCyUUNLmtyxmgLW9qNZ4Z1wAJx7IdSdYuCoAFg+ZB7Y" +
            "jT4wsDQulOrMKhnngKzzLSfyyXSQ/nkRcZGEC4HHUU6l3wv8QVU6A2whsF6O3PhdvGqqOzWDHmaeC3h+tYTBqWaA1/LAGcv0cYFdgFHGsyjib5ZUz1Mncz" +
            "AKyBvfIuAHxcC//PvAkTysPiyw7iAw9T+qKxxYl8lcWlutZw5TCDz+UBL+iGPYctihwcJGbLWZej5LKbBSw4sxq6c79auB80br/cCTj6nSHBgkCf2YmXlg" +
            "8mRAnAk8ioFnvw44yrilBQKrApgmeBFLjbLAJRMsVzTLAruXBFaj9LVS3NlSgCFZmWHnCoAhD4JQINWrokgLjNZlgC13skjgcXJo+Bt6Vy0ARl+VflvuFQI" +
            "PHYDle3PUo+z9o4sCJq12GxJwXChQPiCwBWGOfPeVep59XToAfzi3lImlU8Cg1S6GIDFwfG8pGJaMSsMYvpc5tPrrgEtuSoCKlnsaPvTi4wHbKYup2uB1" +
            "E+DDuP+QsKXhADgLV5geFgBDxiiVWY7d7GS68iGBzWraCx7b6fdJgIzd5IWPdZ43KjU3s4DjZObmbpJbkyoecefz2VLJqk/c+BYobZxbPADAH06lrfF5y" +
            "gu+nZ2nhaJOzhNgkAXt6xxlVxJq5/KF4duwppU534NZdO7megG/PnfwmUdq/Ty/RtE6ct2zD7RAxtKc8Xh8qOr8o3o4HrOSYUI8ThbSqXV77GDLxFm4qBa" +
            "+0ORfKmrdgW2qldqmOXDCNTVr90/q4zE78knOJejH8I1dVz/IGhlLxcKarp6Y/KOuKA8yCzQs6aOJPXbq2RqAhW8qUBRVrjjF207kbWpum7iW2uHh27cn" +
            "BRUc9hv95E+/oVVBt+223bbbdts+rdbUVXZrrqLq+GBQCz4mnjxZ1qzLm0u4ZlJ8pl+IzdZJ/Jcl9lAzP8WTJbup8tdqfCwr9SPlRBUtfryAmTqEIv54ns" +
            "y5WPkT4w9nNk3WKbM3GPqYmj1JAqgketWdWWpCUnVmfDf4600c3mlJxKhObDbd5NiT7IJhNc7zvnbeTOqHE4eXj8YzUejXZtKP1P83mfz8889j2xClb9OJ" +
            "u6aMJ2z2ynLwuQBvJuLeAtW2J/l4RZnN8OyKNmaToZAUxMmNdZTkOU40SxXU6iKPsern4/hSsNIm28PlyYDWcLXMQ8TqR4kSTY5U69jmINXI4PH78bk0Oau" +
            "+OVF1S12z98dijlIqFo7Pz3V2LIjoVdWe8Xk9yC2yCTS2Gc1rVY94nx7Mkvkc7Tx5JtdhlE4BtLNqvNdYF1vd8+SOugm/y7JmZKsSqp2E/KqN+fOYl2jrk" +
            "RChKqdBXE01Y59vVMpnRnxBHFFVUl2cSldn5/zotpHNyRiwg896TQpW8by/dWgnt1flgM8lYPHjNdsw4sslrq+WBVaccXIDz/EMe+vw95HWI6MIuCQkJi6" +
            "nZlQS6WWArapQDntWDFw1tUTF7szimttbB4QjtteldJ9JWKh7LQZW7Lt3482lCT/dmp0BVt2qPRHXZc3A3lY53juB184N8adt30mqoxlgGG0n75TwDBKwZ" +
            "GzfiVVahVTeFjqUBwZMFY3niRMDq66iJHXpC4HBqtRsYd3WjEhTNXH7oebaFwLXZ2JWC+zUWsmOF1w45wJ4hnVcNkgulvAk+mXmFAE7YJar8Svo61mVjgzn" +
            "EBI3yEhjYLTRyTz+RcDW0RrWN5RYwo4zGavMhGjxnKv6Swb42I5iO6XCX9X4YwJMhWvNFn0uBrajX+SCSwI8gQOunYmyYR7YhuwVmjaOgQ9BAvaRkF0MnBn" +
            "D6oSslBoDq6o243VqbTa+CHicFPQUZ02+NrKE1yzFie3OhWMYXENsNWNg9cipa05cXswB58ewOnY0beIe8X7MLgA+nNQ1zRDyYWP4ZMY8oAScG/hJ79UZn" +
            "MixxW3YyRiG66YdTuIS2kVWuqrA0BGW6s6EA8O5HecrI+Lju36hW4qBnTdsyZT2TmCVKjZ2xH/EgBXHpfNoszfFY1gpR8l0uzbDQ4xFmdqJothoPTAtNx7q" +
            "FwA3qihXYQIAmPZX2bhWRLcPo8kFEhZu6ZiJ9sSdMa9g8NGcAZ44DGDGriQDLqls+YA6FvHc8XkqSLL3pdKnQ6dWxCO0UsAgGlew2I1iK41bnRmPtO5MmJl" +
            "9y/e1+YTO4YVuiQNbDrsilnPEfmoUGy1exlVnbJ3bGvnh0oMj4rfqQj+0o5SAZ+IYFsqC9WTismHhnB/FRusBrVXg2mPPiiItblvWjvj874T16KdDcWK2/X" +
            "CWdUsx8BHFtSdHwp3xEqwA1mw5KNWFokxm5EjBfpAuc1CL2zzTeSudzLJF4R6XvYnKt8avpCPWNJ5MJncYC5tmnEwKgJUjfhnGs8nbP+EVJwHp8ZV22dt3n" +
            "aP05LQj7uoHiVIPHGGsFPfoWJGAHfcoybqsw5858PicfnA4O3dURZuM+WYHEglFUX9Ohd/aESQV2BxHA2sqrix3iJMjfurDn5h2muOfUAbKJDe/Cu1PPztM" +
            "Q9T6G+fPigLHPLQgzfv5RFzSsQO6Z711xvKDJ1RncsgKy+rhz45mKvqhyF/M8ZtDHf6dcUnUwXjr4ncnb9/yv7U3Y7gOyiEcXzvR4tRI1ya4vDb9imPYJp" +
            "qqHE94jqjUbeya4rz5maq4CgQF7NKqh/DH1xbsrpcW19yxcslf3sznAlhHv5G7hEU7ntxIOV26XZNnui2sWerVj3Hbbtttu2237bZ9qu3/A7nKVCSUaoEN" +
            "AAAAAElFTkSuQmCC"

    private val embeddedPngBytes: ByteArray by lazy {
        Base64.decode(PART_1 + PART_2 + PART_3, Base64.DEFAULT)
    }

    @Suppress("DiscouragedApi")
    fun loadPngBytes(context: Context): ByteArray {
        val resId = context.resources.getIdentifier("img_iaz_makalah_logo", "drawable", context.packageName)
        if (resId != 0) {
            runCatching {
                BitmapFactory.decodeResource(context.resources, resId)
            }.getOrNull()?.let { bmp ->
                val out = ByteArrayOutputStream()
                if (bmp.compress(Bitmap.CompressFormat.PNG, 95, out) && out.size() > 0) {
                    return out.toByteArray()
                }
            }
        }
        return embeddedPngBytes
    }

    fun loadBitmap(context: Context): Bitmap? {
        val bytes = loadPngBytes(context)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    fun loadBase64DataUrl(context: Context): String {
        val b64 = Base64.encodeToString(loadPngBytes(context), Base64.NO_WRAP)
        return "data:image/png;base64,$b64"
    }

    @Composable
    fun rememberIazMakalahLogoBitmap(): ImageBitmap? {
        val context = LocalContext.current
        return remember(context) {
            loadBitmap(context)?.asImageBitmap()
        }
    }
}
